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

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Utility class for searching corresponding source of class file.
 */
final class SourceSearcher {
    private static final String TARGET_CLASSES_PATH_SEGMENT = "\\target\\classes\\".replace("\\", File.separator);

    private static final String TARGET_CLASSES_PATH_SEGMENT_REGEX =
            File.separatorChar == '\\' ? TARGET_CLASSES_PATH_SEGMENT.replace("\\", "\\\\") :
                    TARGET_CLASSES_PATH_SEGMENT;

    private static String removeInternalClassNameAndAddJavaExt(String originalPathString) {
        Path originalPath = Paths.get(originalPathString);

        String originalPathWithoutFileName;

        Path originalPathParent = originalPath.getParent();
        if (originalPathParent == null) {
            originalPathWithoutFileName = "";
        } else {
            originalPathWithoutFileName = originalPathParent.toString();
        }

        String fileName = originalPath.getFileName().toString();

        int dollarCharIndex = fileName.indexOf('$');
        String mainClassName = fileName.substring(0, dollarCharIndex);

        String parentPath = originalPathParent != null ? (originalPathWithoutFileName + File.separator) : "";

        return parentPath + mainClassName + ".java";
    }

    static String searchSourceByMultipleMeans(String classFilePath) {

        if (!Files.isRegularFile(Paths.get(classFilePath))) {
            return "";
        }

        String simpleReplaceResult = SourceSearcher.searchSourceFileBySimpleReplacing(classFilePath);

        if (Files.isRegularFile(Paths.get(simpleReplaceResult))) {
            return simpleReplaceResult;
        }

        String generatedSourcesResult = SourceSearcher.searchSourceFileInGeneratedSources(classFilePath);

        if (!generatedSourcesResult.isEmpty()) {
            return generatedSourcesResult;
        }

        // Still can't find source file. Return an empty string.
        return "";
    }

    static String searchSourceFileBySimpleReplacing(String classFilePath) {
        String simpleReplaceResult;

        String classesPathString = "\\target\\classes\\".replace("\\", File.separator);
        String sourcesPathString = "\\src\\main\\java\\".replace("\\", File.separator);

        String sourceFilePathByReplace = classFilePath.replace(classesPathString, sourcesPathString)
                .replace(".class", ".java");

        // Normally should be an inner class when there's a dollar sign,
        if (classFilePath.lastIndexOf('$') != -1 &&
                // To prevent the edge case that use dollar sign in the name of source file.
                !Files.isRegularFile(Paths.get(sourceFilePathByReplace))
        ) {
            simpleReplaceResult = removeInternalClassNameAndAddJavaExt(sourceFilePathByReplace);
        } else {
            simpleReplaceResult = sourceFilePathByReplace;
        }

        if (!Files.isRegularFile(Paths.get(simpleReplaceResult))) {
            return "";
        }

        return simpleReplaceResult;
    }

    static String searchSourceFileInGeneratedSources(String classFilePath) {
        Path packageAndClassFile = Paths.get(classFilePath.split(TARGET_CLASSES_PATH_SEGMENT_REGEX)[1]);
        Path packagePath = packageAndClassFile.getParent();
        Path classFileName = packageAndClassFile.getFileName();
        Path javaFileNameReplaceOnly = Paths.get(classFileName.toString().replace(".class", ".java"));

        Path projectRootAndModuleName = Paths.get(classFilePath.split(TARGET_CLASSES_PATH_SEGMENT_REGEX)[0]);

        Path generatedSourcesFolder = projectRootAndModuleName.resolve(Paths.get("target", "generated-sources"));

        try (Stream<Path> filesStream = Files.walk(generatedSourcesFolder)) {

            String javaFileNameToSearch = javaFileNameReplaceOnly.toString().lastIndexOf('$') != -1 ?
                    removeInternalClassNameAndAddJavaExt(javaFileNameReplaceOnly.toString()) :
                    javaFileNameReplaceOnly.toString();

            List<Path> sourceFileList = filesStream.filter(x -> x.endsWith(javaFileNameToSearch))
                    .filter(x -> x.getParent().endsWith(packagePath))
                    .collect(Collectors.toList());

            if (sourceFileList.isEmpty()) {
                // Edge case that the source file name contains dollar sign,
                // use the original name to try again.
                try (Stream<Path> anotherFilesStream = Files.walk(generatedSourcesFolder)) {
                    sourceFileList = anotherFilesStream.filter(x -> x.endsWith(javaFileNameReplaceOnly))
                            .filter(x -> x.getParent().endsWith(packagePath))
                            .collect(Collectors.toList());
                }
            }

            return sourceFileList.size() == 1 ? sourceFileList.get(0).toString() : "";

        } catch (IOException e) {
            // Unable to find.
            e.printStackTrace();
            return "";
        }

        // D:\dubbo\dubbo-plugin\dubbo-triple-servlet\target\generated-sources\java\org\apache\dubbo\rpc\protocol\tri\rest\support\servlet\jakarta
        // D:\dubbo\dubbo-common\target\classes\org\apache\dubbo\common\\utils\LogHelper.class
        // \target\classes\ [0]: Project root + moduleName
        // ~[1]: Package + File Name = org\apache\dubbo\common\\utils\LogHelper.class
        // P.o(~[1]).getParent() = org\apache\dubbo\common\\utils = Package name

        // generated-sources/**/org/...
    }
}
