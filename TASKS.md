# Tasks

## Task 1 — Understand the problem

Read the assessment line by line, with no AI involvement, and write `problem_understanding`.

- Define the constraints of the problem.
- Understand the whole picture.
- Understand the scope.
- Understand the deliverables: build neither less nor more than what is needed, given the time and output
  constraints.

## Task 2 — Plan the strategy

Using `problem_understanding`, plan how to execute and deliver, and list what must be delivered in
`deliverable_requirements` and the testing requirements in `unit_tests`.

- Define the next steps at a high level, once the problem is understood and a possible solution is sketched.

## Task 3 — Database schema

- Write `db_design` with the tables, constraints and indexes, at a high level and without SQL.
- Make sure the design respects the contract and the proposed requirements.
- Find gaps in the design in a loop with the agent, always in plan mode, without accepting the first proposal.
- Have the agent create the DDL script using `db_design` as its reference.

## Task 4 — DTO and repository layer

- Choose the framework for the DTOs and the repositories.
- Create the DTO and repository layer in a loop with the agent.

## Task 5 — Tests first (TDD)

- Write `test_design`, listing the specific unit and Hurl tests, the testing constraints and the TDD strategy.
- Write the unit tests, knowing they will all fail.
- Write the Hurl tests, knowing they will all fail.

## Task 6 — Service and controller layer

- Build the controllers from the contract defined in `problem_understanding`.
- Build the services from the API that the TDD tests defined in `test_design`:
  - an event service in charge of receiving events;
  - a trace service that returns and computes the flow status.
- Handle exceptions in a controller advice that produces the error output.
- Loop with the agent until the tests pass.

## Task 7 — Review loop with agents

- Launch three agents in parallel, each with a fresh context: refactor, fresh eyes and bug hunter.
- Discuss their findings and keep what is valuable.

## Task 8 — Manual test loop

- Run the app and test the flows manually.
- Run the Hurl tests.
- Fix what comes up and repeat.

## Task 9 — Deliverables

- Turn the draft task list into this `TASKS.md`.
- Condense the AI usage notes into a readable and concise `AI_USAGE.md`.
- Build the `README.md` from what was implemented, the analysis notes and the design notes.

