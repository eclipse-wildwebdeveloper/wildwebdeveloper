/*******************************************************************************
 * Copyright (c) 2026 Red Hat Inc. and others.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Contributors:
 *  Angelo ZERR (Red Hat Inc.) - initial implementation
 *******************************************************************************/
package org.eclipse.wildwebdeveloper.xml.internal;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.lsp4j.jsonrpc.json.adapters.EitherTypeAdapter;
import org.eclipse.lsp4j.jsonrpc.json.adapters.EnumTypeAdapter;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;

/**
 * Json Utilities
 */
public class JsonUtils {

	private static Gson gson = getDefaultGsonBuilder().create();

	public static <T> T toModel(Object object, Class<T> clazz) {
		if (object == null) {
			return null;
		}
		if (clazz == null) {
			throw new IllegalArgumentException("Class can not be null");
		}
		if (object instanceof JsonElement) {
			return gson.fromJson((JsonElement) object, clazz);
		}
		if (object instanceof Map) {
			return gson.fromJson(gson.toJsonTree(object), clazz);
		}
		if (clazz.isInstance(object)) {
			return clazz.cast(object);
		}
		return null;
	}

	private static GsonBuilder getDefaultGsonBuilder() {
		return new GsonBuilder() //
				.registerTypeAdapterFactory(new EnumTypeAdapter.Factory()) //
				.registerTypeAdapterFactory(new EitherTypeAdapter.Factory());
	}

	/**
	 * Loads a list of objects from a preference store.
	 * 
	 * @param <T>   the type of objects in the list
	 * @param store the preference store
	 * @param key   the preference key
	 * @param clazz the class of the objects in the list
	 * @return a list of objects, or an empty list if preference is null/empty or
	 *         parsing fails
	 */
	public static <T> List<T> getList(IPreferenceStore store, String key, Class<T> clazz) {
		String json = store.getString(key);
		return loadList(json, clazz);
	}

	/**
	 * Loads a list of objects from a JSON array string.
	 * 
	 * @param <T>   the type of objects in the list
	 * @param json  the JSON array string to parse
	 * @param clazz the class of the objects in the list
	 * @return a list of objects, or an empty list if json is null/empty or parsing
	 *         fails
	 */
	private static <T> List<T> loadList(String json, Class<T> clazz) {
		List<T> entries = new ArrayList<>();
		if (json == null || json.trim().isEmpty()) {
			return entries;
		}
		try {
			JsonElement element = JsonParser.parseString(json);
			if (element.isJsonArray()) {
				JsonArray array = element.getAsJsonArray();
				for (int i = 0; i < array.size(); i++) {
					T entry = toModel(array.get(i), clazz);
					if (entry != null) {
						entries.add(entry);
					}
				}
			}
		} catch (Exception e) {
			// Log or handle parse error silently
		}
		return entries;
	}

	/**
	 * Saves a list of objects to a preference store.
	 * 
	 * @param store   the preference store
	 * @param key     the preference key
	 * @param entries the list of objects to serialize
	 */
	public static void setValue(IPreferenceStore store, String key, List<?> entries) {
		String json = toJsonArray(entries);
		store.setValue(key, json);
	}

	/**
	 * Saves a list of objects to a preference default store.
	 * 
	 * @param store   the preference store
	 * @param key     the preference key
	 * @param entries the list of objects to serialize
	 */
	public static void setDefault(IPreferenceStore store, String key, List<?> entries) {
		String json = toJsonArray(entries);
		store.setDefault(key, json);
	}

	/**
	 * Saves a list of objects to a JSON array string.
	 * 
	 * @param entries the list of objects to serialize
	 * @return a JSON array string, or an empty string if the list is null or empty
	 */
	private static String toJsonArray(List<?> entries) {
		if (entries == null || entries.isEmpty()) {
			return "";
		}
		JsonArray array = new JsonArray();
		for (Object entry : entries) {
			JsonElement element = gson.toJsonTree(entry);
			array.add(element);
		}
		return array.toString();
	}
}
