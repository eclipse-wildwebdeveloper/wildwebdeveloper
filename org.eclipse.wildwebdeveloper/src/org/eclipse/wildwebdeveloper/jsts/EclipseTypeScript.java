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

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Path;
import java.util.Enumeration;
import java.util.Optional;

import org.eclipse.core.runtime.FileLocator;
import org.eclipse.core.runtime.ILog;
import org.eclipse.core.runtime.Platform;
import org.eclipse.wildwebdeveloper.Activator;

/**
 * Locates the TypeScript 7 shipped in the fragment for the current platform.
 */
public final class EclipseTypeScript {

	private EclipseTypeScript() {
	}

	/**
	 * @return the native tsc executable, or empty if there is no fragment for this
	 *         platform
	 */
	public static Optional<Path> findNativeTsc() {
		String name = Platform.OS_WIN32.equals(Platform.getOS()) ? "tsc.exe" : "tsc";
		// Also searches the fragments
		Enumeration<URL> entries = Activator.getDefault().getBundle().findEntries("node_modules/@typescript", name, true);
		if (entries == null) {
			return Optional.empty();
		}
		try {
			File tsc = new File(FileLocator.toFileURL(entries.nextElement()).getPath());
			// p2 sets the permission on installation, but it is missing when the fragment
			// got there in another way
			if (!tsc.canExecute() && !tsc.setExecutable(true)) {
				ILog.get().warn("Not executable: " + tsc);
				return Optional.empty();
			}
			return Optional.of(tsc.toPath());
		} catch (IOException e) {
			ILog.get().error(e.getMessage(), e);
			return Optional.empty();
		}
	}
}
