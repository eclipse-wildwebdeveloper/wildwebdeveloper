/*******************************************************************************
 * Copyright (c) 2022, 2026 Red Hat Inc. and others.
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Contributors:
 *  Angelo ZERR (Red Hat Inc.) - initial implementation
 */
package org.eclipse.wildwebdeveloper.xml.internal.autoinsert;

import static org.eclipse.wildwebdeveloper.xml.internal.ui.preferences.XMLPreferenceClientConstants.XML_PREFERENCES_AUTO_INSERT_CLOSE_TAGS;
import static org.eclipse.wildwebdeveloper.xml.internal.ui.preferences.XMLPreferenceClientConstants.XML_PREFERENCES_AUTO_INSERT_QUOTE_ATTRIBUTES;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.DocumentEvent;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.IDocumentExtension4;
import org.eclipse.jface.text.IDocumentListener;
import org.eclipse.jface.text.ITextInputListener;
import org.eclipse.jface.text.ITextViewer;
import org.eclipse.jface.text.reconciler.IReconciler;
import org.eclipse.jface.text.reconciler.IReconcilingStrategy;
import org.eclipse.lsp4e.LSPEclipseUtils;
import org.eclipse.lsp4e.LanguageServerWrapper;
import org.eclipse.lsp4e.LanguageServers;
import org.eclipse.lsp4j.Position;
import org.eclipse.lsp4j.Range;
import org.eclipse.lsp4j.TextDocumentPositionParams;
import org.eclipse.swt.widgets.Display;
import org.eclipse.wildwebdeveloper.xml.internal.Activator;
import org.eclipse.wildwebdeveloper.xml.internal.XMLLanguageServerAPI;
import org.eclipse.wildwebdeveloper.xml.internal.autoinsert.AutoInsertParams.AutoInsertKind;

/**
 * {@link IReconciler} implementation used to support auto close tags , features
 * provides by the LemMinx XML language server with the custom 'xml/autoInsert'
 * LSP request.
 *
 */
public class XMLAutoInsertReconciler implements IReconciler {

	/** Snippet placeholder for the final cursor position. */
	private static final String PLACEHOLDER_FINAL = "$0";

	/** Snippet placeholder for the first tab stop (e.g. between the quotes). */
	private static final String PLACEHOLDER_FIRST = "$1";

	/**
	 * Everything needed to process one xml/autoInsert round trip, captured at the
	 * time of the user's keystroke.
	 *
	 * @param viewer   the viewer the user typed in (captured, since the field can
	 *                 be reset to null by {@link #uninstall()})
	 * @param display  the display used to come back to the UI thread
	 * @param document the edited document
	 * @param kind     the kind of auto insert (close tag, quote attribute)
	 * @param offset   the offset just after the typed character
	 * @param stamp    the document modification stamp right after the keystroke,
	 *                 used to detect that the user kept typing
	 */
	private record AutoInsertRequest(ITextViewer viewer, Display display, IDocument document, AutoInsertKind kind,
			int offset, long stamp) {
	}

	private IDocument document;

	private ITextViewer viewer;

	private Listener listener;

	// ------------------------------------------------------------------
	// IReconciler
	// ------------------------------------------------------------------

	@Override
	public void install(ITextViewer viewer) {
		this.viewer = viewer;
		listener = new Listener();
		viewer.addTextInputListener(listener);
		// If the viewer already has a document, inputDocumentChanged will never be
		// called: attach the document listener now.
		IDocument existing = viewer.getDocument();
		if (existing != null) {
			listener.inputDocumentChanged(null, existing);
		}
	}

	@Override
	public void uninstall() {
		if (listener != null) {
			if (viewer != null) {
				viewer.removeTextInputListener(listener);
			}
			if (document != null) {
				document.removeDocumentListener(listener);
				document = null;
			}
			listener = null;
		}
		this.viewer = null;
	}

	@Override
	public IReconcilingStrategy getReconcilingStrategy(String contentType) {
		return null;
	}

	// ------------------------------------------------------------------
	// Listener (entry point: the user's keystroke)
	// ------------------------------------------------------------------

	/**
	 * Internal document listener and text input listener.
	 */
	class Listener implements IDocumentListener, ITextInputListener {

		@Override
		public void documentAboutToBeChanged(DocumentEvent e) {
		}

		@Override
		public void documentChanged(DocumentEvent e) {
			autoInsert(e);
		}

		@Override
		public void inputDocumentAboutToBeChanged(IDocument oldInput, IDocument newInput) {
			if (oldInput == document) {
				if (document != null) {
					document.removeDocumentListener(this);
				}
				document = null;
			}
		}

		@Override
		public void inputDocumentChanged(IDocument oldInput, IDocument newInput) {
			document = newInput;
			if (document == null) {
				return;
			}
			document.addDocumentListener(this);
		}
	}

	// ------------------------------------------------------------------
	// Auto insert workflow
	// ------------------------------------------------------------------

	/**
	 * Entry point called after each document change: checks that the change is a
	 * relevant keystroke, then asks the XML language server for an auto insert.
	 */
	private void autoInsert(DocumentEvent event) {
		// Capture the viewer once: uninstall() can set the field to null at any time.
		final ITextViewer currentViewer = viewer;
		if (currentViewer == null || !isSingleCharInsertion(event) || !isUsable(currentViewer)) {
			return;
		}

		final IDocument doc = event.getDocument();
		final AutoInsertKind kind = getAutoInsertKind(event.getText().charAt(0));
		if (kind == null || !isEnabled(kind) || LSPEclipseUtils.toUri(doc) == null) {
			return;
		}

		// Everything is read here, on the UI thread, before going asynchronous.
		final AutoInsertRequest request = new AutoInsertRequest(currentViewer,
				currentViewer.getTextWidget().getDisplay(), doc, kind, event.getOffset() + 1,
				event.getModificationStamp());

		findXMLLanguageServer(doc).thenAccept(server -> server.ifPresent(info -> requestAutoInsert(info, request)))
				.exceptionally(t -> {
					logError("Error while collecting language servers for xml/autoInsert", t);
					return null;
				});
	}

	/**
	 * Returns the XML language server bound to the given document, if any.
	 */
	private static CompletableFuture<Optional<XMLLanguageServerAPI>> findXMLLanguageServer(IDocument doc) {
		return LanguageServers.forDocument(doc).collectAll((w, ls) -> CompletableFuture.completedFuture(ls))
				.thenApply(lss -> lss.stream().filter(XMLLanguageServerAPI.class::isInstance)
						.map(XMLLanguageServerAPI.class::cast).findAny());
	}

	/**
	 * Sends the custom 'xml/autoInsert' request to the XML language server, and
	 * applies the result on the UI thread.
	 */
	private void requestAutoInsert(XMLLanguageServerAPI server, AutoInsertRequest request) {
		final AutoInsertParams params;
		try {
			params = createAutoInsertParams(request);
		} catch (BadLocationException e) {
			// The document changed in the meantime: nothing to do.
			return;
		}
		server.autoInsert(params).thenAccept(r -> {
			if (r != null) {
				request.display().asyncExec(() -> applyResult(request, r.snippet, r.range));
			}
		}).exceptionally(t -> {
			logError("Error while consuming xml/autoInsert", t);
			return null;
		});
	}

	/**
	 * Builds the xml/autoInsert parameters for the given request.
	 */
	private static AutoInsertParams createAutoInsertParams(AutoInsertRequest request) throws BadLocationException {
		TextDocumentPositionParams position = LSPEclipseUtils.toTextDocumentPosistionParams(request.offset(),
				request.document());
		AutoInsertParams params = new AutoInsertParams();
		params.setPosition(position.getPosition());
		params.setTextDocument(position.getTextDocument());
		params.setKind(request.kind().name());
		return params;
	}

	/**
	 * Applies the snippet returned by the server (UI thread): replaces the text and
	 * moves the cursor to the snippet's placeholder.
	 * <p>
	 * We receive a snippet like:
	 * <ul>
	 * <li>With &lt;foo, after typing '&gt;' (autoClose):
	 * <code>$0&lt;/foo&gt;</code></li>
	 * <li>With &lt;foo attr, after typing '=' (autoQuote): <code>"$1"</code></li>
	 * </ul>
	 * where $0 / $1 mark the position of the cursor.
	 * </p>
	 */
	private void applyResult(AutoInsertRequest request, String snippet, Range range) {
		if (isStale(request) || !isStillInstalled(request.viewer())) {
			return;
		}
		try {
			String text = removePlaceholders(snippet);
			int replaceLength = getReplaceLength(range, request.document());
			request.document().replace(request.offset(), replaceLength, text);

			// Only move the cursor when the snippet asks for it (> 0): otherwise the
			// cursor stays where the document change left it.
			int cursorOffset = getCursorOffset(snippet);
			if (cursorOffset > 0) {
				request.viewer().setSelectedRange(request.offset() + cursorOffset, 0);
			}
		} catch (BadLocationException e) {
			logError("Error while applying xml/autoInsert result", e);
		}
	}

	// ------------------------------------------------------------------
	// Snippet helpers
	// ------------------------------------------------------------------

	/**
	 * Returns the snippet text without its placeholders.
	 */
	private static String removePlaceholders(String snippet) {
		return snippet.replace(PLACEHOLDER_FINAL, "").replace(PLACEHOLDER_FIRST, "");
	}

	/**
	 * Returns the cursor offset relative to the start of the inserted text (without
	 * placeholders): the position of $1 if present, otherwise of $0, otherwise 0.
	 */
	private static int getCursorOffset(String snippet) {
		int placeholder = snippet.indexOf(PLACEHOLDER_FIRST);
		if (placeholder == -1) {
			placeholder = snippet.indexOf(PLACEHOLDER_FINAL);
		}
		if (placeholder == -1) {
			return 0;
		}
		// Placeholders located before the cursor placeholder don't count in the final
		// text, so they are removed to get the real index.
		return removePlaceholders(snippet.substring(0, placeholder)).length();
	}

	/**
	 * Returns the number of characters of the document replaced by the given range
	 * (0 if there is no range).
	 */
	private static int getReplaceLength(Range range, IDocument document) throws BadLocationException {
		if (range == null) {
			return 0;
		}
		Position start = range.getStart();
		Position end = range.getEnd();
		if (start.getLine() == end.getLine()) {
			return end.getCharacter() - start.getCharacter();
		}
		int startOffset = LSPEclipseUtils.toOffset(start, document);
		int endOffset = LSPEclipseUtils.toOffset(end, document);
		return endOffset - startOffset;
	}

	// ------------------------------------------------------------------
	// Guards
	// ------------------------------------------------------------------

	/**
	 * Returns true if the event is the insertion of exactly one character.
	 */
	private static boolean isSingleCharInsertion(DocumentEvent event) {
		return event != null && event.getDocument() != null && event.getLength() == 0 && event.getText() != null
				&& event.getText().length() == 1;
	}

	/**
	 * Returns true if the viewer has a text widget which is not disposed.
	 */
	private static boolean isUsable(ITextViewer viewer) {
		return viewer.getTextWidget() != null && !viewer.getTextWidget().isDisposed();
	}

	/**
	 * Returns true if the viewer of the request is still the installed one and
	 * still usable (not uninstalled, not disposed).
	 */
	private boolean isStillInstalled(ITextViewer requestViewer) {
		return viewer == requestViewer && isUsable(requestViewer);
	}

	/**
	 * Returns true if the document has been modified since the keystroke (the user
	 * kept typing), which makes the offset of the request obsolete.
	 */
	private static boolean isStale(AutoInsertRequest request) {
		return request.stamp() != IDocumentExtension4.UNKNOWN_MODIFICATION_STAMP
				&& request.document() instanceof IDocumentExtension4 d4 && d4.getModificationStamp() != request.stamp();
	}

	// ------------------------------------------------------------------
	// Preferences / kinds
	// ------------------------------------------------------------------

	/**
	 * Returns the kind of auto insert triggered by the typed character, or null if
	 * the character doesn't trigger anything.
	 */
	private static AutoInsertKind getAutoInsertKind(char c) {
		return switch (c) {
		case '>', '/' -> AutoInsertKind.autoClose;
		case '=' -> AutoInsertKind.autoQuote;
		default -> null;
		};
	}

	/**
	 * Returns true if the given kind of auto insert is enabled in the preferences.
	 */
	private static boolean isEnabled(AutoInsertKind kind) {
		return switch (kind) {
		case autoClose ->
			Activator.getDefault().getPreferenceStore().getBoolean(XML_PREFERENCES_AUTO_INSERT_CLOSE_TAGS);
		case autoQuote ->
			Activator.getDefault().getPreferenceStore().getBoolean(XML_PREFERENCES_AUTO_INSERT_QUOTE_ATTRIBUTES);
		default -> false;
		};
	}

	// ------------------------------------------------------------------
	// Logging
	// ------------------------------------------------------------------

	/**
	 * Logs an error in the plug-in log (if the plug-in is still active).
	 */
	private static void logError(String message, Throwable t) {
		Activator activator = Activator.getDefault();
		if (activator != null) {
			activator.getLog().error(message, t);
		}
	}

}