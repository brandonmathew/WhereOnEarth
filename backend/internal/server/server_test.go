package server

import (
	"io"
	"log/slog"
	"net/http"
	"net/http/httptest"
	"strings"
	"testing"
)

func testHandler() http.Handler {
	return New(slog.New(slog.NewTextHandler(io.Discard, nil)))
}

func TestHealth(t *testing.T) {
	rec := httptest.NewRecorder()
	testHandler().ServeHTTP(rec, httptest.NewRequest(http.MethodGet, "/health", nil))
	if rec.Code != http.StatusOK {
		t.Fatalf("GET /health = %d, want 200", rec.Code)
	}
	if !strings.Contains(rec.Body.String(), `"ok"`) {
		t.Fatalf("GET /health body = %s, want status ok", rec.Body.String())
	}
}

func TestCrashReportAccepted(t *testing.T) {
	body := `{"appVersion":"0.1.0 (1)","device":"Pixel","report":"stack..."}`
	rec := httptest.NewRecorder()
	req := httptest.NewRequest(http.MethodPost, "/crashes", strings.NewReader(body))
	testHandler().ServeHTTP(rec, req)
	if rec.Code != http.StatusAccepted {
		t.Fatalf("POST /crashes = %d, want 202", rec.Code)
	}
}

func TestCrashReportRejectsInvalidJSON(t *testing.T) {
	rec := httptest.NewRecorder()
	req := httptest.NewRequest(http.MethodPost, "/crashes", strings.NewReader("not json"))
	testHandler().ServeHTTP(rec, req)
	if rec.Code != http.StatusBadRequest {
		t.Fatalf("POST /crashes (bad json) = %d, want 400", rec.Code)
	}
}
