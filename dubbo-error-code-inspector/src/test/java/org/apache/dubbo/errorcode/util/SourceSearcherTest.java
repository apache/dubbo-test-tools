package org.apache.dubbo.errorcode.util;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import javax.xml.transform.Source;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.*;

class SourceSearcherTest {

    private static Path resourceRoot;

    @BeforeAll
    static void init() {
        resourceRoot = Paths.get(FileUtils.getResourceFilePath("FileCacheStore.jcls")).getParent();
    }

    @Test
    void testSearchSourceOfClassFileInGeneratedSources() {
        String source = SourceSearcher.searchSourceByMultipleMeans(
                resourceRoot.resolve(
                        Paths.get("mock-source", "mock-project-with-generated-sources",
                                "target", "classes",
                                "org", "apache", "dubbo", "rpc", "protocol", "tri", "servlet", "jakarta", "TripleFilter.class")

                ).toString()
        );

        Path expectedSourcePath = resourceRoot.resolve(
                Paths.get("mock-source", "mock-project-with-generated-sources",
                        "target", "generated-sources", "java",
                        "org", "apache", "dubbo", "rpc", "protocol", "tri", "servlet", "jakarta", "TripleFilter.java")
        );

        Assertions.assertEquals(
                expectedSourcePath.toString(),
                source
        );
    }

    @Test
    void testSearchSourceOfInternalClassFileInGeneratedSources() {
        String source = SourceSearcher.searchSourceByMultipleMeans(
                resourceRoot.resolve(
                        Paths.get("mock-source", "mock-project-with-generated-sources",
                                "target", "classes",
                                "org", "apache", "dubbo", "rpc", "protocol", "tri", "servlet", "jakarta", "TripleFilter$TripleAsyncListener.class")

                ).toString()
        );

        Path expectedSourcePath = resourceRoot.resolve(
                Paths.get("mock-source", "mock-project-with-generated-sources",
                        "target", "generated-sources", "java",
                        "org", "apache", "dubbo", "rpc", "protocol", "tri", "servlet", "jakarta", "TripleFilter.java")
        );

        Assertions.assertEquals(
                expectedSourcePath.toString(),
                source
        );
    }
}