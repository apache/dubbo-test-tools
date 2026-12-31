package org.apache.dubbo.errorcode.runner.step;

import org.apache.dubbo.errorcode.config.ErrorCodeInspectorConfig;
import org.apache.dubbo.errorcode.model.LoggerMethodInvocation;
import org.apache.dubbo.errorcode.model.MethodDefinition;
import org.apache.dubbo.errorcode.reporter.InspectionResult;
import org.apache.dubbo.errorcode.runner.RunnerStep;
import org.apache.dubbo.errorcode.runner.RunnerStepChain;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Info here.
 */
public class ReportingRunnerStep implements RunnerStep {
    @Override
    public void run(Map<String, Object> data, RunnerStepChain chain) {

        List<String> codes = (List<String>) data.get("codes");
        Map<String, List<MethodDefinition>> illegalInvocationClassesAndLoggerMethods = (Map<String, List<MethodDefinition>>) data.get("illegalInvocationClassesAndLoggerMethods");
        Map<String, List<LoggerMethodInvocation>> invalidLoggerMethodInvocationLocations = (Map<String, List<LoggerMethodInvocation>>) data.get("invalidLoggerMethodInvocationLocations");
        List<String> linksNotReachable = (List<String>) data.get("linksNotReachable");

        InspectionResult inspectionResult = getInspectionResult(
                codes,
                illegalInvocationClassesAndLoggerMethods,
                invalidLoggerMethodInvocationLocations,
                linksNotReachable);

        ErrorCodeInspectorConfig.REPORTERS.forEach(x -> x.report(inspectionResult));

        chain.run(data);
    }

    private static InspectionResult getInspectionResult(List<String> codes,
                                                        Map<String, List<MethodDefinition>> illegalInvocationClassesAndLoggerMethods,
                                                        Map<String, List<LoggerMethodInvocation>> invalidLoggerMethodInvocationLocations,
                                                        List<String> linksNotReachable) {
        InspectionResult inspectionResult = new InspectionResult();

        inspectionResult.setAllErrorCodes(
                codes.stream()
                        .distinct()
                        .sorted().collect(Collectors.toList()));

        inspectionResult.setLinkNotReachableErrorCodes(linksNotReachable);
        inspectionResult.setIllegalInvocations(illegalInvocationClassesAndLoggerMethods);
        inspectionResult.setInvalidLoggerMethodInvocationLocations(invalidLoggerMethodInvocationLocations);

        return inspectionResult;
    }
}
