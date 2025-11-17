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

import java.io.IOException;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.Locale;

import org.apache.hadoop.classification.InterfaceAudience;
import org.apache.hadoop.classification.InterfaceStability;
import org.apache.hadoop.fs.BlockLocation;
import org.apache.hadoop.fs.PathIsDirectoryException;
import org.apache.hadoop.util.StringUtils;

/**
 * Shell command that exposes {@code FileSystem#getFileBlockLocations}
 * information in a human-readable form.
 */
@InterfaceAudience.Private
@InterfaceStability.Unstable
class GetFileBlockLocations extends FsCommand {
  static final String NAME = "getfileblocklocations";
  static final String USAGE = "[-offset <n>] [-length <n>] <path> ...";
  static final String DESCRIPTION =
      "Show the block layout returned by FileSystem#getFileBlockLocations "
      + "for each supplied <path>. Optional -offset and -length arguments "
      + "limit the range that is inspected. By default the full file is used.";

  private long offset = 0L;
  private Long length = null;

  public static void registerCommands(CommandFactory factory) {
    factory.addClass(GetFileBlockLocations.class, "-getfileblocklocations");
  }

  @Override
  protected void processOptions(LinkedList<String> args) throws IOException {
    CommandFormat format = new CommandFormat(1, Integer.MAX_VALUE);
    format.addOptionWithValue("offset");
    format.addOptionWithValue("length");
    format.parse(args);

    offset = parseNonNegativeLong(format.getOptValue("offset"), "offset", 0L);
    String lengthOpt = format.getOptValue("length");
    length = lengthOpt == null
        ? null
        : parseNonNegativeLong(lengthOpt, "length", null);
  }

  @Override
  protected void processPath(PathData item) throws IOException {
    if (item.stat.isDirectory()) {
      throw new PathIsDirectoryException(item.toString());
    }

    long start = Math.min(offset, Math.max(0L, item.stat.getLen()));
    long requestedLength = length == null
        ? Math.max(0L, item.stat.getLen() - start)
        : length.longValue();

    BlockLocation[] locations =
        item.fs.getFileBlockLocations(item.stat, start, requestedLength);
    if (locations == null || locations.length == 0) {
      out.printf(Locale.ROOT, "%s\tno block locations%n", item.toString());
      return;
    }

    for (int idx = 0; idx < locations.length; idx++) {
      BlockLocation loc = locations[idx];
      String hosts;
      String names;
      String topology;
      try {
        hosts = formatArray(loc.getHosts());
        names = formatArray(loc.getNames());
        topology = formatArray(loc.getTopologyPaths());
      } catch (IOException ioe) {
        throw new IOException("Unable to read block metadata for "
            + item.toString(), ioe);
      }
      out.printf(Locale.ROOT,
          "%s\tblock=%d\toffset=%d\tlength=%d\thosts=%s\tnames=%s"
              + "\ttopology=%s\tcachedHosts=%s%n",
          item.toString(),
          idx,
          loc.getOffset(),
          loc.getLength(),
          hosts,
          names,
          topology,
          formatArray(loc.getCachedHosts()));
    }
  }

  private long parseNonNegativeLong(String value, String optName,
      Long defaultValue) throws IOException {
    if (value == null) {
      if (defaultValue == null) {
        throw new IOException("Missing required value for -" + optName);
      }
      return defaultValue;
    }
    try {
      long parsed = Long.parseLong(value);
      if (parsed < 0) {
        throw new IllegalArgumentException(
            "-" + optName + " must be >= 0 but was " + parsed);
      }
      return parsed;
    } catch (NumberFormatException nfe) {
      throw new IllegalArgumentException(
          "Invalid numeric value for -" + optName + ": " + value, nfe);
    }
  }

  private String formatArray(String[] values) {
    if (values == null || values.length == 0) {
      return "-";
    }
    return StringUtils.join(",", Arrays.asList(values));
  }
}

