package org.apache.dubbo.errorcode.runner.step;

import org.apache.dubbo.errorcode.linktest.LinkTestingForkJoinTask;
import org.apache.dubbo.errorcode.runner.RunnerStep;
import org.apache.dubbo.errorcode.runner.RunnerStepChain;

import java.util.List;
import java.util.Map;

/**
 * Info here.
 */
public class LinkTestingRunnerStep implements RunnerStep {
    @Override
    public void run(Map<String, Object> data, RunnerStepChain chain) {
        System.out.println("Finding error codes that document links are not reachable...");
        long millis1 = System.currentTimeMillis();

        List<String> linksNotReachable = LinkTestingForkJoinTask.findDocumentMissingErrorCodes((List<String>) data.get("codes"));

        long millis2 = System.currentTimeMillis();
        System.out.println("Milliseconds elapsed: " + (millis2 - millis1));
        System.out.println();

        data.put("linksNotReachable", linksNotReachable);

        chain.run(data);
    }
}
