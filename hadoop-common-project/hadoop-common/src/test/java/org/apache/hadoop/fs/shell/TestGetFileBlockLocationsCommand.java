/**
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.apache.hadoop.fs.shell;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.LinkedList;

import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.test.GenericTestUtils;
import org.junit.Before;
import org.junit.Test;

/**
 * Tests for {@link GetFileBlockLocations}.
 */
public class TestGetFileBlockLocationsCommand {
  private Configuration conf;
  private GetFileBlockLocations command;
  private ByteArrayOutputStream buffer;

  @Before
  public void setUp() throws Exception {
    conf = new Configuration();
    conf.set("fs.defaultFS", "file:///");
    command = new GetFileBlockLocations();
    command.setConf(conf);
    buffer = new ByteArrayOutputStream();
    command.out = new PrintStream(buffer, true, StandardCharsets.UTF_8.name());
    command.err = command.out;
  }

  @Test
  public void testCommandOutputsBlockInformation() throws Exception {
    File testDir = GenericTestUtils.getTestDir("getfileblocklocations");
    Files.createDirectories(testDir.toPath());
    File file = new File(testDir, "data.bin");
    Files.write(file.toPath(), "test-data".getBytes(StandardCharsets.UTF_8));

    int exitCode = command.run(file.toURI().getPath());
    assertEquals(0, exitCode);

    String output = buffer.toString(StandardCharsets.UTF_8.name());
    assertTrue(output.contains("block=0"));
    assertTrue(output.contains("offset=0"));
    assertTrue(output.contains("length=" + file.length()));
  }

  @Test(expected = IllegalArgumentException.class)
  public void testNegativeOffsetIsRejected() throws IOException {
    LinkedList<String> args = new LinkedList<String>();
    args.add("-offset");
    args.add("-1");
    args.add("/tmp/file");
    command.processOptions(args);
  }
}

