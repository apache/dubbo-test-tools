package org.apache.dubbo.errorcode.runner;

import java.util.Map;

/**
 * Info here.
 *

 */
public interface RunnerStep {
    void run(Map<String, Object> data, RunnerStepChain chain);
}
