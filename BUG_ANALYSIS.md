# Embabel Package Dependency Bug Analysis

## Summary

**Confirmed**: Embabel has a package-dependent bug where agents outside of `com.embabel.*` packages are not discovered by the platform.

## Reproduction Steps

1. **Original State** - Agent in `com.embabel.tripper.agent` package ✅ WORKS
2. **Moved Agent** - Agent moved to `org.example.travel.agent` package ❌ FAILS

## Root Cause

The `ScanConfiguration` in Embabel is hardcoded to scan only specific packages:

```
ComponentConfiguration initialized: Scanning com.embabel.agent and com.embabel.example packages.
```

Even when we explicitly added component scanning in the application:

```kotlin
@SpringBootApplication(scanBasePackages = [
    "com.embabel.tripper",
    "com.embabel.agent",
    "org.example.travel.agent"  // ❌ This doesn't help!
])
```

## Evidence

### Test Output
```
16:02:52.186 [main] INFO  ScanConfiguration - ComponentConfiguration initialized: Scanning com.embabel.agent and com.embabel.example packages.
16:02:52.207 [main] INFO  AgentDeployer - AgentDeployer scanning disabled: not looking for agents defined as Spring beans
...
Discovered agents: []
```

### Test Results
```
[ERROR] TripperAgentIntegrationTest.agent platform should discover TripperAgent:41 
        TripperAgent should be discovered by the platform. Expected value to be not null.
```

## Issues Found

1. **Hardcoded Package Scanning**: `ScanConfiguration` only scans `com.embabel.agent` and `com.embabel.example`
2. **Bean Scanning Disabled**: `AgentDeployer scanning disabled: not looking for agents defined as Spring beans`
3. **Ignores @SpringBootApplication scanBasePackages**: The explicit component scan packages are ignored by the agent discovery mechanism

## Expected Behavior

Agents should be discovered regardless of their package, as long as:
1. They are annotated with `@Agent`
2. They are in packages configured in `@SpringBootApplication(scanBasePackages = ...)`
3. They are registered as Spring beans

## Actual Behavior

Agents are only discovered if they are in:
- `com.embabel.agent` package
- `com.embabel.example` package

## Impact

This severely limits the flexibility of the framework and forces users to:
- Place their agents in `com.embabel.*` packages (unusual for user code)
- Or use the `com.embabel.example` package (inappropriate for production code)

## Recommendation

The framework should respect Spring's component scanning configuration and discover `@Agent` annotated classes in any scanned package, not just hardcoded ones.

## Test Files Created

- `tripper/src/main/kotlin/org/example/travel/agent/TripperAgent.kt` - Agent moved outside com.embabel
- `tripper/src/main/kotlin/org/example/travel/agent/domain.kt` - Domain classes
- `tripper/src/test/kotlin/org/example/travel/agent/TripperAgentIntegrationTest.kt` - Integration test demonstrating the bug
- `tripper/src/test/resources/application-test.yml` - Test configuration

## Original Working Location

- `tripper/src/main/kotlin/com/embabel/tripper/agent/TripperAgent.kt` (deleted to demonstrate bug)
