/*******************************************************************************
 * Copyright (c) 2019, 2026 Red Hat Inc. and others.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Contributors:
 *   Mickael Istria (Red Hat Inc.) - initial implementation
 *******************************************************************************/
package org.eclipse.wildwebdeveloper.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;

import org.eclipse.core.filebuffers.FileBuffers;
import org.eclipse.core.filebuffers.ITextFileBufferManager;
import org.eclipse.core.filebuffers.LocationKind;
import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.TextSelection;
import org.eclipse.jface.text.source.SourceViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.commands.ICommandService;
import org.eclipse.ui.handlers.IHandlerService;
import org.eclipse.ui.ide.IDE;
import org.eclipse.ui.tests.harness.util.DisplayHelper;
import org.eclipse.ui.texteditor.ITextEditor;
import org.eclipse.wildwebdeveloper.html.autoinsert.AutoInsertParams;
import org.eclipse.wildwebdeveloper.html.autoinsert.HTMLAutoInsertReconciler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(AllCleanRule.class)
public class TestHTML {

    @Test
    public void testHTMLFile() throws Exception {
        final IProject project = ResourcesPlugin.getWorkspace().getRoot()
                .getProject("testHTMLFile" + System.currentTimeMillis());
        project.create(null);
        project.open(null);
        final IFile file = project.getFile("blah.html");
        file.create("FAIL".getBytes(), true, false, null);
        ITextEditor editor = (ITextEditor) IDE
                .openEditor(PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage(), file);
        editor.getDocumentProvider().getDocument(editor.getEditorInput()).set("<style\n<html><");
        assertTrue(Utils.waitForDiagnostic(file, 5000), "Diagnostic not published");
    }

    @Test
    public void testFormat() throws Exception {
        final IProject project = ResourcesPlugin.getWorkspace().getRoot()
                .getProject("testHTMLFile" + System.currentTimeMillis());
        project.create(null);
        project.open(null);
        final IFile file = project.getFile("blah.html");
        file.create("<html><body><a></a></body></html>".getBytes(), true, false, null);
        ITextEditor editor = (ITextEditor) IDE
                .openEditor(PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage(), file);
        editor.setFocus();
        editor.getSelectionProvider().setSelection(new TextSelection(0, 0));
        IHandlerService handlerService = PlatformUI.getWorkbench().getService(IHandlerService.class);
//		assertTrue(PlatformUI.getWorkbench().getService(ICommandService.class).getCommand("org.eclipse.lsp4e.format")
//				.isEnabled());
        DisplayHelper.waitForCondition(editor.getSite().getShell().getDisplay(), 3000, () -> {
            try {
                return PlatformUI.getWorkbench().getService(ICommandService.class)
                        .getCommand("org.eclipse.lsp4e.format").isEnabled();
            } catch (Exception e) {
                return false;
            }
        });

//		AtomicReference<Exception> ex = new AtomicReference<>();
        DisplayHelper.waitForCondition(editor.getSite().getShell().getDisplay(), 3000, () -> {
            try {
                handlerService.executeCommand("org.eclipse.lsp4e.format", null);
                return true;
            } catch (Exception e) {
                return false;
            }
        });
//		if (ex.get() != null) {
//			throw ex.get();
//		}
        DisplayHelper.waitForCondition(editor.getSite().getShell().getDisplay(), 3000,
                () -> editor.getDocumentProvider().getDocument(editor.getEditorInput()).getNumberOfLines() > 1);
    }

    @Test
    public void autoCloseTags() throws Exception {
        final IProject project = ResourcesPlugin.getWorkspace().getRoot()
                .getProject("testHTMLFile" + System.currentTimeMillis());
        project.create(null);
        project.open(null);
        final IFile file = project.getFile("autoCloseTags.html");
        file.create("<foo".getBytes(), true, false, null);
        ITextEditor editor = (ITextEditor) IDE
                .openEditor(PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage(), file);
        IDocument document = editor.getDocumentProvider().getDocument(editor.getEditorInput());
        editor.getSelectionProvider().setSelection(new TextSelection(document, 4, 0));
        document.replace(4, 0, ">");
        editor.getSelectionProvider().setSelection(new TextSelection(document, 5, 0));
        assertTrue(
                DisplayHelper.waitForCondition(PlatformUI.getWorkbench().getDisplay(), 5000,
                        () -> "<foo></foo>".equals(document.get())),
                "Autoclose not done");
    }

    @Test
    public void autoCloseIgnoresStaleResponse() throws Exception {
        final IProject project = ResourcesPlugin.getWorkspace().getRoot()
                .getProject("testHTMLFile" + System.currentTimeMillis());
        project.create(null);
        project.open(null);
        // not an HTML file, so that no real language server answers the requests
        final IFile file = project.getFile("autoCloseStale.txt");
        file.create("<foo\n<bar".getBytes(), true, false, null);
        final CompletableFuture<String> staleResponse = new CompletableFuture<>();
        final CompletableFuture<String> freshResponse = new CompletableFuture<>();
        final Queue<CompletableFuture<String>> responses = new ArrayDeque<>(List.of(staleResponse, freshResponse));
        final HTMLAutoInsertReconciler reconciler = new HTMLAutoInsertReconciler() {
            @Override
            protected CompletableFuture<String> requestAutoInsert(IDocument document, AutoInsertParams params) {
                return responses.remove();
            }
        };
        final Display display = PlatformUI.getWorkbench().getDisplay();
        final ITextFileBufferManager bufferManager = FileBuffers.getTextFileBufferManager();
        bufferManager.connect(file.getFullPath(), LocationKind.IFILE, null);
        final Shell shell = new Shell(display);
        try {
            final IDocument document = bufferManager.getTextFileBuffer(file.getFullPath(), LocationKind.IFILE)
                    .getDocument();
            final SourceViewer viewer = new SourceViewer(shell, null, SWT.NONE);
            reconciler.install(viewer);
            viewer.setDocument(document);

            // first request, for <bar>
            final int end = document.getLength();
            viewer.setSelectedRange(end, 0);
            document.replace(end, 0, ">");
            viewer.setSelectedRange(end + 1, 0);
            // second request, for <foo>, invalidates the first one
            viewer.setSelectedRange(4, 0);
            document.replace(4, 0, ">");
            viewer.setSelectedRange(5, 0);
            assertTrue(responses.isEmpty(), "Both requests should have been sent");

            freshResponse.complete("$0</foo>");
            assertTrue(DisplayHelper.waitForCondition(display, 5000, () -> "<foo></foo>\n<bar>".equals(document.get())),
                    "Autoclose not done");

            staleResponse.complete("$0</bar>");
            // the stale response is processed before anything posted after it
            final AtomicBoolean drained = new AtomicBoolean();
            display.asyncExec(() -> drained.set(true));
            assertTrue(DisplayHelper.waitForCondition(display, 5000, drained::get), "UI queue not drained");
            assertEquals("<foo></foo>\n<bar>", document.get(), "Stale response was applied");
        } finally {
            reconciler.uninstall();
            shell.dispose();
            bufferManager.disconnect(file.getFullPath(), LocationKind.IFILE, null);
        }
    }
}
