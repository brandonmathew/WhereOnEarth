// Command server is the WhereOnEarth backend: one process hosting the REST
// API, the game WebSockets, and matchmaking.
//
// It is deliberately a monolith. The free hosting tier allows exactly one
// always-on service (see docs/PLAN.md), so everything lives here and all
// durable state goes to the external Postgres database (Neon).
package main

import (
	"context"
	"log/slog"
	"net/http"
	"os"
	"os/signal"
	"syscall"
	"time"

	"github.com/brandonmathew/WhereOnEarth/backend/internal/server"
)

func main() {
	logger := slog.New(slog.NewJSONHandler(os.Stdout, nil))

	port := os.Getenv("PORT")
	if port == "" {
		port = "8080" // Render sets PORT; 8080 is the local default.
	}

	srv := &http.Server{
		Addr:              ":" + port,
		Handler:           server.New(logger),
		ReadHeaderTimeout: 10 * time.Second,
	}

	// Graceful shutdown: finish in-flight requests instead of dropping
	// live games when the platform restarts the service.
	ctx, stop := signal.NotifyContext(context.Background(), syscall.SIGINT, syscall.SIGTERM)
	defer stop()
	go func() {
		<-ctx.Done()
		shutdownCtx, cancel := context.WithTimeout(context.Background(), 10*time.Second)
		defer cancel()
		_ = srv.Shutdown(shutdownCtx)
	}()

	logger.Info("whereonearth backend listening", "port", port)
	if err := srv.ListenAndServe(); err != nil && err != http.ErrServerClosed {
		logger.Error("server exited", "error", err)
		os.Exit(1)
	}
}
