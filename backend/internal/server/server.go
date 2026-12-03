// Package server wires the HTTP routes of the WhereOnEarth backend and the
// middleware every route shares (panic recovery, request logging).
package server

import (
	"encoding/json"
	"log/slog"
	"net/http"
	"runtime/debug"
	"time"
)

// New returns the root HTTP handler with all routes registered.
func New(logger *slog.Logger) http.Handler {
	mux := http.NewServeMux()

	// /health is the UptimeRobot keep-alive target and the platform health
	// check. It must stay cheap and dependency-free: if it touched the
	// database, Neon's compute would never be allowed to sleep.
	mux.HandleFunc("GET /health", func(w http.ResponseWriter, r *http.Request) {
		writeJSON(w, http.StatusOK, map[string]string{"status": "ok"})
	})

	// Crash reports sent (by the player's choice) from the Android crash
	// screen. Persistence to Neon lands with the database issue; for now
	// the report is accepted and written to the structured log so no
	// report a player sends is silently dropped.
	mux.HandleFunc("POST /crashes", func(w http.ResponseWriter, r *http.Request) {
		var report struct {
			AppVersion string `json:"appVersion"`
			Device     string `json:"device"`
			Report     string `json:"report"`
		}
		if err := json.NewDecoder(http.MaxBytesReader(w, r.Body, 1<<20)).Decode(&report); err != nil {
			writeJSON(w, http.StatusBadRequest, map[string]string{"error": "invalid report"})
			return
		}
		logger.Info("crash report received",
			"appVersion", report.AppVersion,
			"device", report.Device,
			"report", report.Report,
		)
		writeJSON(w, http.StatusAccepted, map[string]string{"status": "received"})
	})

	return recoverMiddleware(logger, logMiddleware(logger, mux))
}

// recoverMiddleware turns a panic in any handler into a clean 500 for that
// one request, logged with a stack trace. A bug in one route must never
// take the monolith — and every live game on it — down.
func recoverMiddleware(logger *slog.Logger, next http.Handler) http.Handler {
	return http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		defer func() {
			if rec := recover(); rec != nil {
				logger.Error("handler panic recovered",
					"path", r.URL.Path,
					"panic", rec,
					"stack", string(debug.Stack()),
				)
				writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "internal error"})
			}
		}()
		next.ServeHTTP(w, r)
	})
}

// logMiddleware emits one structured line per request.
func logMiddleware(logger *slog.Logger, next http.Handler) http.Handler {
	return http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		start := time.Now()
		next.ServeHTTP(w, r)
		logger.Info("request",
			"method", r.Method,
			"path", r.URL.Path,
			"duration_ms", time.Since(start).Milliseconds(),
		)
	})
}

func writeJSON(w http.ResponseWriter, status int, body any) {
	w.Header().Set("Content-Type", "application/json")
	w.WriteHeader(status)
	_ = json.NewEncoder(w).Encode(body)
}
