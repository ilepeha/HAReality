# Deployment Guide

Back to [Documentation Index](./index.md)

## Current State

This repository now includes CI validation plus manual multi-environment deploy/rollback workflow scaffolding with provider-agnostic placeholders.

## CI Pipeline

File: `.github/workflows/android-ci.yml`

- `unit-and-assemble`:
  - JDK 17 setup
  - Gradle wrapper validation
  - Unit tests (`testDebugUnitTest`, `:app:testDevDebugUnitTest`)
  - `:app:assembleDevDebug`
- `instrumentation-smoke` (pull requests only):
  - macOS runner + Android emulator
  - Connected tests for `:app` (`devDebug`) and `:feature:arviewer`
- `coverage-report`:
  - Kover XML/HTML report generation
  - Coverage verification (`koverVerify`) as gate

## Delivery Workflows

Files:

- `.github/workflows/deploy-multi-env.yml`
- `.github/workflows/rollback-environment.yml`

These workflows provide `dev` / `stage` / `prod` deployment orchestration and rollback placeholders where provider-specific CLI/API calls should be integrated.

## Build Artifacts

- Dev debug APK: `:app:assembleDevDebug`
- Stage/prod release variants are configured by flavor + build type.

## Release Steps (Repository-Visible)

1. Configure environment-scoped secrets.
2. Run test + coverage gates in CI.
3. Validate production secrets: `:app:validateProdSecrets`.
4. Trigger deploy workflow with release tag and target environment.
5. Promote in order: `dev` -> `stage` -> `prod`.

## To Be Confirmed

- Release signing configuration and keystore management process.
- Provider-specific deployment implementation for workflow placeholders.
- App store distribution tooling (Fastlane/Play publishing) integration details.
