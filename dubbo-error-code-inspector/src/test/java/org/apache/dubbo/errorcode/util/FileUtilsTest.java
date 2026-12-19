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

import org.apache.dubbo.errorcode.config.ErrorCodeInspectorConfig;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Tests of FileUtils.
 */
class FileUtilsTest {
    @Test
    void testLoadConfigurationFileInResources() {
        Assertions.assertTrue(
            FileUtils.loadConfigurationFileInResources("exclusions.cfg")
                .contains("dubbo-common\\target\\classes\\org\\apache\\dubbo\\common\\logger\\support\\FailsafeLogger.class"));
    }

    @Test
    void testOpenFileAsByteArray() {
        String path = FileUtils.getResourceFilePath("FileCacheStore.jcls");
        byte[] bytes = FileUtils.openFileAsByteArray(path);

        byte[] magic = new byte[]{(byte) 0xCA, (byte) 0xFE, (byte) 0xBA, (byte) 0xBE};
        byte[] actualBytes = new byte[]{bytes[0], bytes[1], bytes[2], bytes[3]};

        Assertions.assertArrayEquals(magic, actualBytes);
    }

    @Test
    void testIgnoranceOfGetAllClassFilesInDirectory() {
        ErrorCodeInspectorConfig.EXCLUSIONS.add(
                "testing-mock-source\\target\\classes\\org\\apache\\dubbo\\errorcode\\mock\\GrandChildClass.class"
                        .replace('\\', File.separatorChar));

        Path rootOfResources = Paths.get(FileUtils.getResourceFilePath("FileCacheStore.jcls")).getParent();

        Path mockCodeBasePath = Paths.get(rootOfResources.toString(), "mock-source");
        Path mockModulePath = Paths.get(mockCodeBasePath.toString(), "testing-mock-source");
        Path fileToIgnore = Paths.get(mockModulePath.toString(), "target", "classes",
                "org", "apache", "dubbo", "errorcode", "mock", "GrandChildClass.class");

        Assertions.assertFalse(FileUtils.getAllClassFilesInDirectory(mockCodeBasePath, mockModulePath).contains(fileToIgnore));
    }

    @Test
    void testGetSourceFilePathFallsBackToGeneratedSources(@TempDir Path tempDir) throws IOException {
        Path classFile = tempDir.resolve(Paths.get("target", "classes", "org", "apache", "dubbo", "jakarta", "GeneratedClass.class"));
        Path generatedSource = tempDir.resolve(Paths.get("target", "generated-sources", "java", "org", "apache", "dubbo", "jakarta", "GeneratedClass.java"));
        Files.createDirectories(classFile.getParent());
        Files.createDirectories(generatedSource.getParent());
        Files.createFile(classFile);
        Files.createFile(generatedSource);

        String resolved = FileUtils.getSourceFilePathFromClassFilePath(classFile.toString());
        Assertions.assertEquals(generatedSource.toString(), resolved);
    }

    @Test
    void testGetSourceFilePathHandlesNestedInnerClassInGeneratedSources(@TempDir Path tempDir) throws IOException {
        Path innerClassFile = tempDir.resolve(Paths.get("target", "classes", "org", "apache", "dubbo", "jakarta", "GeneratedClass$Inner$Deep.class"));
        Path generatedSource = tempDir.resolve(Paths.get("target", "generated-sources", "java", "org", "apache", "dubbo", "jakarta", "GeneratedClass.java"));
        Files.createDirectories(innerClassFile.getParent());
        Files.createDirectories(generatedSource.getParent());
        Files.createFile(innerClassFile);
        Files.createFile(generatedSource);

        String resolved = FileUtils.getSourceFilePathFromClassFilePath(innerClassFile.toString());
        Assertions.assertEquals(generatedSource.toString(), resolved);
    }

    @Test
    void testGetSourceFilePathPrefersMainSourcesWhenPresent(@TempDir Path tempDir) throws IOException {
        Path classFile = tempDir.resolve(Paths.get("target", "classes", "org", "apache", "dubbo", "MainClass.class"));
        Path mainSource = tempDir.resolve(Paths.get("src", "main", "java", "org", "apache", "dubbo", "MainClass.java"));
        Path generatedSource = tempDir.resolve(Paths.get("target", "generated-sources", "java", "org", "apache", "dubbo", "MainClass.java"));
        Files.createDirectories(classFile.getParent());
        Files.createDirectories(mainSource.getParent());
        Files.createDirectories(generatedSource.getParent());
        Files.createFile(classFile);
        Files.createFile(mainSource);
        Files.createFile(generatedSource);

        String resolved = FileUtils.getSourceFilePathFromClassFilePath(classFile.toString());
        Assertions.assertEquals(mainSource.toString(), resolved);
    }
}
