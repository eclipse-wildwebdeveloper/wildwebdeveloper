/*******************************************************************************
 * Copyright (c) 2026 Aleksandar Kurtakov and others.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Contributors:
 *   Aleksandar Kurtakov - initial implementation
 *******************************************************************************/
package org.eclipse.wildwebdeveloper.jsts;

import java.io.IOException;
import java.io.Reader;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import org.eclipse.core.runtime.ILog;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Finds the TypeScript installed as a dependency of a project.
 */
public final class ProjectTypeScript {

	/** First major version without tsserver, providing a language server itself. */
	private static final int FIRST_NATIVE_MAJOR_VERSION = 7;

	private ProjectTypeScript() {
	}

	/**
	 * Returns the <code>tsc</code> launcher script of the project's TypeScript, if
	 * that version provides its own language server (TypeScript 7 and later).
	 *
	 * @param rootUri the project location, may be <code>null</code>
	 * @return the script to run with Node.js, or empty if the project has no
	 *         TypeScript installed or an older one based on tsserver
	 */
	public static Optional<Path> findNativeTsc(URI rootUri) {
		return findPackageJson(rootUri, "typescript").flatMap(ProjectTypeScript::getNativeTsc);
	}

	/**
	 * @param rootUri the project location, may be <code>null</code>
	 * @return whether the project has Vue installed
	 */
	static boolean isVueProject(URI rootUri) {
		return findPackageJson(rootUri, "vue").isPresent();
	}

	private static Optional<Path> findPackageJson(URI rootUri, String name) {
		if (rootUri == null || !"file".equals(rootUri.getScheme())) {
			return Optional.empty();
		}
		// Same lookup as Node.js: the closest node_modules wins, so that hoisted
		// dependencies of a monorepo are found too
		for (Path dir = Path.of(rootUri); dir != null; dir = dir.getParent()) {
			Path packageJson = dir.resolve("node_modules").resolve(name).resolve("package.json");
			if (Files.isRegularFile(packageJson)) {
				return Optional.of(packageJson);
			}
		}
		return Optional.empty();
	}

	private static Optional<Path> getNativeTsc(Path packageJson) {
		try (Reader reader = Files.newBufferedReader(packageJson)) {
			JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
			String version = json.get("version").getAsString();
			if (Integer.parseInt(version.substring(0, version.indexOf('.'))) < FIRST_NATIVE_MAJOR_VERSION) {
				return Optional.empty();
			}
			// The location differs between versions: bin/tsc up to 7.1, bin/tsc.js later
			String tsc = json.getAsJsonObject("bin").get("tsc").getAsString();
			return Optional.of(packageJson.resolveSibling(tsc).normalize()).filter(Files::isRegularFile);
		} catch (IOException | RuntimeException e) { // missing or unexpected content
			ILog.get().warn("Cannot read the TypeScript version from " + packageJson, e);
			return Optional.empty();
		}
	}
}
