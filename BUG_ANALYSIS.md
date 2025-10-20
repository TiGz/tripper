# Embabel Agent Discovery Bug Analysis

## Summary

**Confirmed**: Embabel's agent discovery mechanism has issues where agents in certain packages are not discovered by the platform, even when:
1. They are properly annotated with `@Agent`
2. They are registered as Spring beans via component scanning
3. Bean scanning is explicitly enabled in configuration

## Test Setup

Created two identical agents to demonstrate the bug:

1. **TripperAgent** - Located in `org.example.travel.agent` package
2. **OtherTripperAgent** - Located in `com.embabel.agent` package

Both agents:
- Use the same `@ConfigurationProperties("embabel.tripper")`
- Have identical `@Action` methods
- Are registered as Spring beans (confirmed by test)

## Actual Test Results

### Spring Bean Registration: ✅ BOTH WORK
```
TripperAgent beans found: 1
  - Bean name: tripperAgent, class: org.example.travel.agent.TripperAgent
OtherTripperAgent beans found: 1
  - Bean name: otherTripperAgent, class: com.embabel.agent.OtherTripperAgent
```

### Agent Platform Discovery: ❌ NEITHER WORK
```
AgentDeployer scanning enabled: deploying 0 agents defined as Spring beans
...
Agents discovered by AgentPlatform: 0
```

### Component Scanning Evidence
```
Beans in org.example.travel.agent package: 2
  - tripperAgent
  - embabel.tripper-org.example.travel.agent.TripperConfig

Beans in com.embabel.agent package: 86
  - otherTripperAgent
  - [... 85 other framework beans ...]
```

## Root Cause Analysis

The issue is NOT simply about package restrictions. The deeper problem is:

1. **ScanConfiguration Hardcoded Packages**: The framework scans only `com.embabel.agent` and `com.embabel.example`:
   ```
   ComponentConfiguration initialized: Scanning com.embabel.agent and com.embabel.example packages.
   ```

2. **Bean Scanning Enabled But Ineffective**: Despite configuration:
   ```yaml
   embabel:
     agent:
       platform:
         scanning:
           bean: true
   ```
   The `AgentDeployer` reports: `deploying 0 agents defined as Spring beans`

3. **@SpringBootApplication scanBasePackages Ignored**: The application explicitly configures:
   ```kotlin
   @SpringBootApplication(scanBasePackages = [
       "com.embabel.tripper",
       "com.embabel.agent",
       "org.example.travel.agent"
   ])
   ```
   But this is ignored by the agent discovery mechanism.

## Issues Identified

### Issue 1: Hardcoded Package Scanning
- `ScanConfiguration` only scans `com.embabel.agent` and `com.embabel.example`
- Custom packages in `@SpringBootApplication` are ignored
- Configuration property `embabel.agent.platform.scanning.packages` appears to be ignored

### Issue 2: Bean Scanning Not Working
- Even with `bean: true` in configuration
- Even with agents registered as Spring beans
- Even when agents are in the "approved" `com.embabel.agent` package
- AgentDeployer finds 0 agents

### Issue 3: Test vs Runtime Behavior
- The test profile may have different behavior than runtime
- Need to verify if this is a test-specific issue or affects runtime as well

## Expected Behavior

Agents should be discovered when:
1. They are annotated with `@Agent`
2. They are registered as Spring beans (via `@Component` or component scanning)
3. Bean scanning is enabled: `embabel.agent.platform.scanning.bean: true`

Package location should not matter when using bean scanning mode.

## Test Configuration

### Application Setup
```kotlin
@SpringBootApplication(scanBasePackages = [
    "com.embabel.tripper",
    "com.embabel.agent",
    "org.example.travel.agent"
])
@ConfigurationPropertiesScan(basePackages = [
    "com.embabel.tripper",
    "org.example.travel.agent"
])
@EnableAgents(
    loggingTheme = LoggingThemes.SEVERANCE,
    mcpServers = [McpServers.DOCKER_DESKTOP],
)
class TripperApplication
```

### Test Configuration (application-test.yml)
```yaml
embabel:
  agent:
    platform:
      scanning:
        bean: true
        packages:
          - org.example.travel.agent
```

## Impact

**SEVERE**: The agent discovery mechanism is fundamentally broken in test mode (and possibly runtime):
- Agents in `org.example.travel.agent` are not discovered ❌
- Agents in `com.embabel.agent` are not discovered ❌
- Bean scanning configuration is not working ❌

This prevents users from:
1. Placing agents in their own packages
2. Testing agents properly
3. Using the framework outside of very specific package structures

## Recommendations

1. **Fix Bean Scanning**: Make `embabel.agent.platform.scanning.bean: true` actually work
2. **Respect Spring Configuration**: Honor `@SpringBootApplication(scanBasePackages = ...)`
3. **Fix Package Configuration**: Make `embabel.agent.platform.scanning.packages` work as documented
4. **Default Behavior**: Consider making bean scanning the default, with annotation scanning as fallback

## Test Files

### Created
- `tripper/src/main/kotlin/org/example/travel/agent/TripperAgent.kt` - Agent in custom package
- `tripper/src/main/kotlin/org/example/travel/agent/domain.kt` - Domain classes
- `tripper/src/main/kotlin/com/embabel/agent/OtherTripperAgent.kt` - Agent in "approved" package
- `tripper/src/test/kotlin/org/example/travel/agent/TripperAgentIntegrationTest.kt` - Integration test
- `tripper/src/test/resources/application-test.yml` - Test configuration

### Test Results
```
[ERROR] TripperAgentIntegrationTest.agent platform should discover OtherTripperAgent but NOT TripperAgent:48 
        OtherTripperAgent (in com.embabel.agent package) should be discovered by the platform. 
        Expected value to be not null.
```

**Note**: The test was designed to show that OtherTripperAgent would be discovered (in com.embabel.agent) while TripperAgent would not (in org.example.travel.agent). However, the actual result shows NEITHER agent is discovered, indicating a more fundamental problem with agent discovery in test mode.
