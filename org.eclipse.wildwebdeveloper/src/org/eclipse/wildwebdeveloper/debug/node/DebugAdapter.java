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
 *   Aleksandar Kurtakov - initial API and implementation
 *******************************************************************************/
package org.eclipse.wildwebdeveloper.debug.node;

import java.io.File;
import java.io.IOException;
import java.net.ServerSocket;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;

import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.ILog;
import org.eclipse.debug.core.DebugEvent;
import org.eclipse.debug.core.DebugException;
import org.eclipse.debug.core.DebugPlugin;
import org.eclipse.debug.core.IDebugEventSetListener;
import org.eclipse.debug.core.ILaunch;
import org.eclipse.debug.core.model.IDebugTarget;
import org.eclipse.debug.core.model.IProcess;

/**
 * The vscode-js-debug server process used by the Node.js launch and attach
 * delegates.
 */
final class DebugAdapter {

	private final ILaunch launch;
	private final Process process;
	private final IProcess debugProcess;
	private final String portSuffix;
	private final StringBuilder output = new StringBuilder();
	private final AtomicReference<String> host = new AtomicReference<>(); // sometimes ::1, sometimes 127.0.0.1...

	/**
	 * @return a free local port, or 0 if none could be found
	 */
	static int findFreePort() {
		try (ServerSocket serverSocket = new ServerSocket(0)) {
			return serverSocket.getLocalPort();
		} catch (IOException ex) {
			ILog.get().error(ex.getMessage(), ex);
			return 0;
		}
	}

	/**
	 * Starts the debug adapter as a process of the launch.
	 *
	 * @param port the port the adapter listens on, which must be the first
	 *             argument after the adapter script in the command line
	 */
	static DebugAdapter start(ILaunch launch, String[] commandLine, File workingDirectory, String[] environment,
			int port) throws CoreException {
		Process process = DebugPlugin.exec(commandLine, workingDirectory, environment, false);
		return new DebugAdapter(launch, process, port);
	}

	private DebugAdapter(ILaunch launch, Process process, int port) {
		this.launch = launch;
		this.process = process;
		this.portSuffix = ":" + port; //$NON-NLS-1$
		this.debugProcess = DebugPlugin.newProcess(launch, process, "debug adapter"); //$NON-NLS-1$
		// The "listening <host>:<port>" announcement may be delivered split across
		// several stream monitor callbacks, so the output is accumulated and the
		// whole buffer is parsed on every callback instead of each chunk alone.
		debugProcess.getStreamsProxy().getOutputStreamMonitor().addListener((text, _) -> {
			if (text == null || text.isEmpty()) {
				return;
			}
			synchronized (output) {
				output.append(text);
				if (host.get() == null) {
					int listeningIndex = output.indexOf("listening"); //$NON-NLS-1$
					if (listeningIndex >= 0) {
						for (String word : output.substring(listeningIndex).split("\\s+")) { //$NON-NLS-1$
							if (word.endsWith(portSuffix)) {
								host.set(word.substring(0, word.length() - portSuffix.length()));
								break;
							}
						}
					}
				}
			}
		});
	}

	/**
	 * Surfaces the adapter's stderr in the error log: it is otherwise only visible
	 * in the consoles and makes remote/troubleshooted launches hard to diagnose.
	 */
	void logErrorOutput() {
		debugProcess.getStreamsProxy().getErrorStreamMonitor().addListener((text, _) -> {
			if (text != null && !text.isEmpty()) {
				ILog.get().warn("Debug adapter (stderr): " + text.trim()); //$NON-NLS-1$
				System.err.println("Debug adapter (stderr): " + text.trim()); //$NON-NLS-1$
			}
		});
	}

	/**
	 * Waits until the adapter announces the host and port it listens on.
	 *
	 * @return the announced host, or <code>null</code> if it was not announced in
	 *         time
	 */
	String awaitListening(Duration timeout) {
		Instant deadline = Instant.now().plus(timeout);
		while (host.get() == null && Instant.now().isBefore(deadline)) {
			try {
				Thread.sleep(100);
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
				break;
			}
		}
		return host.get();
	}

	/**
	 * @return the adapter's standard output so far
	 */
	String getOutput() {
		synchronized (output) {
			return output.toString();
		}
	}

	boolean isAlive() {
		return process.isAlive();
	}

	/**
	 * Terminates the adapter once all debug targets and other processes of the
	 * launch have terminated.
	 */
	void terminateWithLaunch() {
		DebugPlugin.getDefault().addDebugEventListener(new IDebugEventSetListener() {
			@Override
			public void handleDebugEvents(DebugEvent[] events) {
				if (Arrays.stream(events).anyMatch(event -> event.getKind() == DebugEvent.TERMINATE
						&& event.getSource() instanceof final IDebugTarget target && target.getLaunch() == launch)
						&& Arrays.stream(launch.getDebugTargets()).allMatch(IDebugTarget::isTerminated)
						&& List.of(debugProcess).equals(Arrays.stream(launch.getProcesses())
								.filter(Predicate.not(IProcess::isTerminated)).toList())) {
					try {
						debugProcess.terminate();
					} catch (DebugException ex) {
						process.destroy();
					}
					DebugPlugin.getDefault().removeDebugEventListener(this);
				}
			}
		});
	}
}
