/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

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
    void testSearchSourceOfClassFileInMainSources() {
        String source = SourceSearcher.searchSourceByMultipleMeans(
                resourceRoot.resolve(
                        Paths.get("mock-source", "mock-project-with-generated-sources",
                                "target", "classes",
                                "org", "apache", "dubbo", "rpc", "protocol", "tri", "servlet", "TripleFilter.class")

                ).toString()
        );

        Path expectedSourcePath = resourceRoot.resolve(
                Paths.get("mock-source", "mock-project-with-generated-sources",
                        "src", "main", "java",
                        "org", "apache", "dubbo", "rpc", "protocol", "tri", "servlet", "TripleFilter.java")
        );

        Assertions.assertEquals(
                expectedSourcePath.toString(),
                source
        );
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

    @Test
    void testSearchSourceOfNestedClasses() {
        String source = SourceSearcher.searchSourceByMultipleMeans(
                resourceRoot.resolve(
                        Paths.get("mock-source", "mock-project-with-nested-inner-classes",
                                "target", "classes",
                                "org", "apache", "dubbo", "errorcode", "nested", "Test1$Test2$Test3.class")

                ).toString()
        );

        Path expectedSourcePath = resourceRoot.resolve(
                Paths.get("mock-source", "mock-project-with-nested-inner-classes",
                        "src", "main", "java",
                        "org", "apache", "dubbo", "errorcode", "nested", "Test1.java")
        );

        Assertions.assertEquals(
                expectedSourcePath.toString(),
                source
        );
    }

    @Test
    void testSearchSourceOfClassNameWithDollarSign() {
        String source = SourceSearcher.searchSourceByMultipleMeans(
                resourceRoot.resolve(
                        Paths.get("mock-source", "mock-project-with-nested-inner-classes",
                                "target", "classes",
                                "org", "apache", "dubbo", "errorcode", "nested", "Test4$Test5.class")

                ).toString()
        );

        Path expectedSourcePath = resourceRoot.resolve(
                Paths.get("mock-source", "mock-project-with-nested-inner-classes",
                        "src", "main", "java",
                        "org", "apache", "dubbo", "errorcode", "nested", "Test4$Test5.java")
        );

        Assertions.assertEquals(
                expectedSourcePath.toString(),
                source
        );
    }

    @Test
    void testSearchSourceInGeneratedSourcesOfClassNameWithDollarSign() {
        String source = SourceSearcher.searchSourceByMultipleMeans(
                resourceRoot.resolve(
                        Paths.get("mock-source", "mock-project-with-nested-inner-classes",
                                "target", "classes",
                                "org", "apache", "dubbo", "errorcode", "nested", "Test5$Test6.class")

                ).toString()
        );

        Path expectedSourcePath = resourceRoot.resolve(
                Paths.get("mock-source", "mock-project-with-nested-inner-classes",
                        "target", "generated-sources", "java",
                        "org", "apache", "dubbo", "errorcode", "nested", "Test5$Test6.java")
        );

        Assertions.assertEquals(
                expectedSourcePath.toString(),
                source
        );
    }

    @Test
    void testSearchSourceOfMissingFile() {
        String source = SourceSearcher.searchSourceByMultipleMeans(
                resourceRoot.resolve(
                        Paths.get("mock-source", "none.txt")
                ).toString()
        );

        Assertions.assertEquals(
                "",
                source
        );
    }
}