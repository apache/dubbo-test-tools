package org.apache.dubbo.errorcode.runner.step;

import org.apache.dubbo.errorcode.extractor.InvalidLoggerInvocationLocator;
import org.apache.dubbo.errorcode.extractor.JdtBasedInvalidLoggerInvocationLocator;
import org.apache.dubbo.errorcode.model.LoggerMethodInvocation;
import org.apache.dubbo.errorcode.model.MethodDefinition;
import org.apache.dubbo.errorcode.runner.RunnerStep;
import org.apache.dubbo.errorcode.runner.RunnerStepChain;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Info here.
 */
public class LoadingIllegalLoggerMethodInvocationRunnerStep implements RunnerStep {

    private static final InvalidLoggerInvocationLocator INVALID_LOGGER_INVOCATION_LOCATOR = new JdtBasedInvalidLoggerInvocationLocator();

    @Override
    public void run(Map<String, Object> data, RunnerStepChain chain) {
        System.out.println("Locating illegal logger method invocations...");
        long millis1 = System.currentTimeMillis();

        Map<String, List<MethodDefinition>> illegalLoggerMethodInvocations = (Map<String, List<MethodDefinition>>) data.get("illegalLoggerMethodInvocations");

        Map<String, List<MethodDefinition>> illegalInvocationClassesAndLoggerMethods = illegalLoggerMethodInvocations.entrySet()
                .stream()
                .filter(e -> !e.getValue().isEmpty())
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));

        Map<String, List<LoggerMethodInvocation>> invalidLoggerMethodInvocationLocations = new HashMap<>();

        Set<String> illegalInvocationClasses = illegalInvocationClassesAndLoggerMethods.keySet();
        illegalInvocationClasses.forEach(x ->
                invalidLoggerMethodInvocationLocations.put(
                        x, INVALID_LOGGER_INVOCATION_LOCATOR.locateInvalidLoggerInvocation(x)
                )
        );

        long millis2 = System.currentTimeMillis();
        System.out.println("Milliseconds elapsed: " + (millis2 - millis1));

        data.put("illegalInvocationClassesAndLoggerMethods", illegalInvocationClassesAndLoggerMethods);
        data.put("illegalLoggerMethodInvocations", illegalLoggerMethodInvocations);
        data.put("invalidLoggerMethodInvocationLocations", invalidLoggerMethodInvocationLocations);

        chain.run(data);
    }
}
