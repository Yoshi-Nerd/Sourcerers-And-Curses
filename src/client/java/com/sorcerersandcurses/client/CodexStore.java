package com.sorcerersandcurses.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sorcerersandcurses.SorcerersMod;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Codex de Maldições e melhores notas do Treino guiado (Fase 6B). Guardado só no cliente, em
 * {@code config/sorcerers-codex.json}, para não mexer no formato do save ({@code FORMAT_VERSION}). Por isso
 * vale por instalação (todos os mundos juntos). Atualizado só em eventos raros (abate, fim de desafio).
 */
public final class CodexStore {
	/** Uma espécie registrada: id do tipo de entidade, abates e maior Grau visto. */
	public static final class Entry {
		public final String typeId;
		public int kills;
		public int bestGrade = -1;

		Entry(String typeId) {
			this.typeId = typeId;
		}
	}

	private static final Map<String, Entry> ENTRIES = new LinkedHashMap<>();
	/** Melhor nota por desafio de treino (índice do desafio → 0=S .. 3=C; -1 = nunca concluído). */
	public static final int[] trainingBest = {-1, -1, -1};
	private static boolean loaded;

	private CodexStore() {}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("sorcerers-codex.json");
	}

	public static void load() {
		loaded = true;
		Path p = file();
		if (!Files.exists(p)) {
			return;
		}
		try {
			JsonObject o = JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8)).getAsJsonObject();
			if (o.has("entries")) {
				for (var e : o.getAsJsonObject("entries").entrySet()) {
					JsonObject v = e.getValue().getAsJsonObject();
					Entry en = new Entry(e.getKey());
					en.kills = v.has("kills") ? v.get("kills").getAsInt() : 0;
					en.bestGrade = v.has("grade") ? v.get("grade").getAsInt() : -1;
					ENTRIES.put(e.getKey(), en);
				}
			}
			if (o.has("training")) {
				JsonObject t = o.getAsJsonObject("training");
				for (int i = 0; i < trainingBest.length; i++) {
					String k = Integer.toString(i);
					trainingBest[i] = t.has(k) ? t.get(k).getAsInt() : -1;
				}
			}
		} catch (RuntimeException | IOException e) {
			SorcerersMod.LOGGER.warn("sorcerers-codex.json inválido: {}", e.toString());
		}
	}

	public static void save() {
		JsonObject entries = new JsonObject();
		for (Entry e : ENTRIES.values()) {
			JsonObject v = new JsonObject();
			v.addProperty("kills", e.kills);
			v.addProperty("grade", e.bestGrade);
			entries.add(e.typeId, v);
		}
		JsonObject t = new JsonObject();
		for (int i = 0; i < trainingBest.length; i++) {
			t.addProperty(Integer.toString(i), trainingBest[i]);
		}
		JsonObject o = new JsonObject();
		o.add("entries", entries);
		o.add("training", t);
		try {
			Files.createDirectories(file().getParent());
			Files.writeString(file(), o.toString(), StandardCharsets.UTF_8);
		} catch (IOException e) {
			SorcerersMod.LOGGER.warn("não foi possível salvar sorcerers-codex.json: {}", e.toString());
		}
	}

	/** Abate registrado (chamado no descarregamento de uma entidade morta que o jogador acertou). */
	public static void kill(String typeId, int grade) {
		if (!loaded) {
			load();
		}
		Entry e = ENTRIES.computeIfAbsent(typeId, Entry::new);
		e.kills++;
		if (grade > e.bestGrade) {
			e.bestGrade = grade;
		}
		save();
	}

	public static void training(int challenge, int grade) {
		if (!loaded) {
			load();
		}
		if (trainingBest[challenge] < 0 || grade < trainingBest[challenge]) {
			trainingBest[challenge] = grade;
			save();
		}
	}

	/** Cópia ordenada por abates (só para a tela do Codex, ao abrir). */
	public static List<Entry> sorted() {
		if (!loaded) {
			load();
		}
		List<Entry> list = new ArrayList<>(ENTRIES.values());
		list.sort((a, b) -> Integer.compare(b.kills, a.kills));
		return list;
	}
}
