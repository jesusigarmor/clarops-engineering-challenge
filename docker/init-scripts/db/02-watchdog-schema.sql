SET
search_path TO clarops_challenge_schema;

CREATE
  TABLE
    IF NOT EXISTS trace(
      id UUID NOT NULL,
      trace_id VARCHAR(128) NOT NULL,
      status VARCHAR(32) NOT NULL,
      last_event_name VARCHAR(100) NOT NULL,
      last_event_result VARCHAR(16) NOT NULL,
      next_expected_event VARCHAR(100),
      next_expected_before TIMESTAMPTZ,
      events_received INTEGER NOT NULL DEFAULT 0,
      created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
      updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
      CONSTRAINT pk_trace PRIMARY KEY(id),
      CONSTRAINT uq_trace_trace_id UNIQUE(trace_id),
      CONSTRAINT ck_trace_status CHECK(
        status IN(
          'STARTED',
          'WAITING_OTHER_EVENT',
          'TTL_EXPIRED_FOR_EVENT',
          'COMPLETED'
        )
      ),
      CONSTRAINT ck_trace_last_event_result CHECK(
        last_event_result IN(
          'SUCCESS',
          'ERROR'
        )
      ),
      CONSTRAINT ck_trace_expectation_pair CHECK(
        (
          next_expected_event IS NULL
        )=(
          next_expected_before IS NULL
        )
      ),
      CONSTRAINT ck_trace_status_expectation CHECK(
        (
          status IN(
            'WAITING_OTHER_EVENT',
            'TTL_EXPIRED_FOR_EVENT'
          )
        )=(
          next_expected_event IS NOT NULL
        )
      )
    );

CREATE
  TABLE
    IF NOT EXISTS trace_event(
      id UUID NOT NULL,
      event_id VARCHAR(128) NOT NULL,
      trace_ref UUID NOT NULL,
      event_name VARCHAR(100) NOT NULL,
      RESULT VARCHAR(16) NOT NULL,
      occurred_at TIMESTAMPTZ NOT NULL,
      received_at TIMESTAMPTZ NOT NULL,
      next_expected_event VARCHAR(100),
      next_event_ttl_seconds INTEGER,
      final_event BOOLEAN NOT NULL DEFAULT FALSE,
      metadata JSONB,
      outcome VARCHAR(32) NOT NULL,
      CONSTRAINT pk_trace_event PRIMARY KEY(id),
      CONSTRAINT uq_trace_event_event_id UNIQUE(event_id),
      CONSTRAINT fk_trace_event_trace FOREIGN KEY(trace_ref) REFERENCES trace(id),
      CONSTRAINT ck_trace_event_result CHECK(
        RESULT IN(
          'SUCCESS',
          'ERROR'
        )
      ),
      CONSTRAINT ck_trace_event_expectation_pair CHECK(
        (
          next_expected_event IS NULL
        )=(
          next_event_ttl_seconds IS NULL
        )
      ),
      CONSTRAINT ck_trace_event_final_without_next CHECK(
        NOT final_event
        OR next_expected_event IS NULL
      )
    );
