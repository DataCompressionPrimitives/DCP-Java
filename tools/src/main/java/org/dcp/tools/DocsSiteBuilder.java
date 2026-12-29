/**
 * Copyright 2019-Present DataCompressionPrimitives.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 */
package org.dcp.tools;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** Assembles the static GitHub Pages site from Javadoc and project Markdown documents. */
public final class DocsSiteBuilder {

  private static final String REPOSITORY = "https://github.com/DataCompressionPrimitives/DCP-Java";

  private static final class Page {
    final String source;
    final String destination;
    final String title;

    Page(final String source, final String destination, final String title) {
      this.source = source;
      this.destination = destination;
      this.title = title;
    }
  }

  private static final Page[] PAGES = {
    new Page("README.md", "index.md", "DCP-Java"),
    new Page("DEVELOP.md", "develop.md", "Developing DCP-Java"),
    new Page("IMPLEMENTATIONS.md", "implementations.md", "Implementations"),
    new Page("examples/README.md", "examples.md", "Examples"),
    new Page(
        "examples/src/test/resources/public/README.md", "public-fixtures.md", "Public fixtures"),
    new Page("LICENSE.md", "license.md", "License")
  };

  private DocsSiteBuilder() {}

  /**
   * Assembles the GitHub Pages site.
   *
   * @param args main Javadoc directory, tools Javadoc directory, examples Javadoc directory and
   *     site output directory
   * @throws IOException if a documentation source or Javadoc directory cannot be read or written
   */
  public static void main(final String[] args) throws IOException {
    if (args.length != 4) {
      throw new IllegalArgumentException(
          "Usage: DocsSiteBuilder <main-javadoc-directory> <tools-javadoc-directory>"
              + " <examples-javadoc-directory> <site-directory>");
    }
    final Path root = Paths.get("").toAbsolutePath().normalize();
    final Path javadoc = Paths.get(args[0]).toAbsolutePath().normalize();
    final Path toolsJavadoc = Paths.get(args[1]).toAbsolutePath().normalize();
    final Path examplesJavadoc = Paths.get(args[2]).toAbsolutePath().normalize();
    final Path site = Paths.get(args[3]).toAbsolutePath().normalize();
    validateDirectory(javadoc, "Javadoc");
    validateDirectory(toolsJavadoc, "tools Javadoc");
    validateDirectory(examplesJavadoc, "examples Javadoc");
    deleteRecursively(site);
    Files.createDirectories(site);
    copyRecursively(javadoc, site.resolve("api"));
    copyRecursively(toolsJavadoc, site.resolve("tools-api"));
    copyRecursively(examplesJavadoc, site.resolve("examples-api"));

    for (final Page page : PAGES) {
      final Path source = root.resolve(page.source);
      if (!Files.isRegularFile(source)) {
        throw new IllegalArgumentException("Missing documentation source: " + page.source);
      }
      final String content = new String(Files.readAllBytes(source), StandardCharsets.UTF_8);
      final String frontMatter = "---\nlayout: default\ntitle: " + page.title + "\n---\n";
      Files.write(
          site.resolve(page.destination),
          (frontMatter + rewriteLinks(content, page.source)).getBytes(StandardCharsets.UTF_8));
    }

    Files.write(
        site.resolve("_config.yml"),
        ("title: DCP-Java documentation\n" + "baseurl: /DCP-Java\n" + "markdown: kramdown\n")
            .getBytes(StandardCharsets.UTF_8));
    final Path layouts = site.resolve("_layouts");
    Files.createDirectories(layouts);
    Files.write(layouts.resolve("default.html"), layoutHtml().getBytes(StandardCharsets.UTF_8));
    System.out.println("Assembled GitHub Pages site in " + site);
  }

  private static void validateDirectory(final Path path, final String label) {
    if (!Files.isDirectory(path)) {
      throw new IllegalArgumentException("Missing " + label + " directory: " + path);
    }
  }

  private static String rewriteLinks(final String text, final String source) {
    final Matcher matcher =
        Pattern.compile("(!?\\[(?:[^\\[\\]]|\\[[^\\[\\]]*\\])*\\]\\()([^)]+)(\\))").matcher(text);
    final StringBuffer result = new StringBuffer();
    while (matcher.find()) {
      final String replacement =
          matcher.group(1) + mapLink(matcher.group(2), source) + matcher.group(3);
      matcher.appendReplacement(result, Matcher.quoteReplacement(replacement));
    }
    matcher.appendTail(result);
    return result.toString();
  }

  private static String mapLink(final String target, final String source) {
    String path = target;
    String anchor = "";
    final int hash = path.indexOf('#');
    if (hash >= 0) {
      anchor = path.substring(hash);
      path = path.substring(0, hash);
    }
    if (path.isEmpty()
        || path.startsWith("http://")
        || path.startsWith("https://")
        || path.startsWith("mailto:")
        || path.startsWith("api/")) {
      return path + anchor;
    }
    final int sourceSlash = source.lastIndexOf('/');
    final String baseDirectory = sourceSlash < 0 ? "" : source.substring(0, sourceSlash + 1);
    String normalized;
    try {
      normalized = Paths.get(baseDirectory, path).normalize().toString().replace('\\', '/');
    } catch (final RuntimeException exception) {
      normalized = path;
    }
    if (normalized.equals("README.md") || normalized.equals("index.md")) {
      return "index.html" + anchor;
    }
    if (normalized.equals("examples") || normalized.equals("examples/")) {
      return "examples.html" + anchor;
    }
    for (final Page page : PAGES) {
      if (normalized.equals(page.source)) {
        return page.destination.substring(0, page.destination.length() - 3) + ".html" + anchor;
      }
    }
    if (normalized.startsWith("examples/")) {
      return REPOSITORY + "/tree/main/" + stripTrailingSlash(normalized) + anchor;
    }
    return REPOSITORY + "/blob/main/" + normalized + anchor;
  }

  private static String stripTrailingSlash(final String path) {
    return path.endsWith("/") ? path.substring(0, path.length() - 1) : path;
  }

  private static void deleteRecursively(final Path path) throws IOException {
    if (!Files.exists(path)) return;
    final List<Path> paths = new ArrayList<>();
    try (Stream<Path> stream = Files.walk(path)) {
      stream.forEach(paths::add);
    }
    for (int index = paths.size() - 1; index >= 0; index--) {
      Files.delete(paths.get(index));
    }
  }

  private static void copyRecursively(final Path source, final Path destination)
      throws IOException {
    Files.createDirectories(destination);
    try (Stream<Path> stream = Files.walk(source)) {
      for (final Path entry : (Iterable<Path>) stream::iterator) {
        final Path target = destination.resolve(source.relativize(entry).toString());
        if (Files.isDirectory(entry)) {
          Files.createDirectories(target);
        } else {
          Files.createDirectories(target.getParent());
          Files.copy(entry, target);
        }
      }
    }
  }

  private static String layoutHtml() {
    return "<!doctype html>\n"
        + "<html lang=\"en\">\n"
        + "<head>\n"
        + "  <meta charset=\"utf-8\">\n"
        + "  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">\n"
        + "  <title>{{ page.title | default: site.title }}</title>\n"
        + "  <style>\n"
        + "    body { font-family: system-ui, sans-serif; line-height: 1.5; margin: 0; color: #1f2328; }\n"
        + "    header { background: #0b3d6e; color: #fff; padding: 0.75rem 1.25rem; }\n"
        + "    header a { color: #fff; margin-right: 1rem; text-decoration: none; }\n"
        + "    main { max-width: 980px; margin: 0 auto; padding: 1.25rem; }\n"
        + "    pre { background: #f6f8fa; padding: 0.75rem; overflow: auto; }\n"
        + "    code { background: #f6f8fa; padding: 0.1rem 0.25rem; }\n"
        + "  </style>\n"
        + "</head>\n"
        + "<body>\n"
        + "  <header>\n"
        + "    <a href=\"{{ '/' | relative_url }}\"><strong>DCP-Java</strong></a>\n"
        + "    <a href=\"{{ '/develop.html' | relative_url }}\">Developing</a>\n"
        + "    <a href=\"{{ '/implementations.html' | relative_url }}\">Implementations</a>\n"
        + "    <a href=\"{{ '/examples.html' | relative_url }}\">Examples</a>\n"
        + "    <a href=\"{{ '/public-fixtures.html' | relative_url }}\">Fixtures</a>\n"
        + "    <a href=\"{{ '/api/' | relative_url }}\">API Javadoc</a>\n"
        + "    <a href=\"{{ '/tools-api/' | relative_url }}\">Tools Javadoc</a>\n"
        + "    <a href=\"{{ '/examples-api/' | relative_url }}\">Examples Javadoc</a>\n"
        + "  </header>\n"
        + "  <main>{{ content }}</main>\n"
        + "</body>\n"
        + "</html>\n";
  }
}
