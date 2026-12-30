/*
 * BC Reborn
 *
 * Copyright (c) 2011-2017, SpaceToad and the BuildCraft Team
 * Copyright (c) 2025-2026 peco2282
 *
 * Contains original work and code derived from BuildCraft.
 *
 * Licensed under the Minecraft Mod Public License 1.0 (MMPL).
 * See LICENSE for details.
 */
package com.peco2282.bcreborn.transport.test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.peco2282.bcreborn.BCRebornTransport;
import com.peco2282.bcreborn.transport.gates.GateDefinition;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;

/**
 * The English and Japanese language files must hold the same keys, and the keys that code builds at run time must
 * exist. Client verification found English text with the Japanese language: keys that only the 1.7.10
 * {@code en_US.lang} had, which 1.20 does not read.
 */
@GameTestHolder(BCRebornTransport.MODID)
public class TranslationGameTests {
  /** Every namespace that ships a language file. */
  private static final String[] NAMESPACES = {"bcreborn", "bcreborntransport"};

  private static Set<String> keys(String language) {
    Set<String> keys = new HashSet<>();
    for (String namespace : NAMESPACES) {
      String path = "/assets/" + namespace + "/lang/" + language + ".json";
      try (InputStream in = TranslationGameTests.class.getResourceAsStream(path)) {
        if (in == null) throw new IllegalStateException("Missing language file " + path);
        JsonObject json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        keys.addAll(json.keySet());
      } catch (java.io.IOException e) {
        throw new IllegalStateException("Cannot read " + path, e);
      }
    }
    return keys;
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void japaneseHasEveryEnglishKey(GameTestHelper helper) {
    Set<String> english = keys("en_us");
    Set<String> japanese = keys("ja_jp");
    Set<String> missing = new TreeSet<>(english);
    missing.removeAll(japanese);
    Set<String> extra = new TreeSet<>(japanese);
    extra.removeAll(english);
    helper.assertTrue(missing.isEmpty(), "Keys without Japanese: " + missing);
    helper.assertTrue(extra.isEmpty(), "Japanese keys without English: " + extra);

    // Keys that code builds at run time (gate tooltip, power limiter, robot and blueprint names).
    for (GateDefinition.GateMaterial material : GateDefinition.GateMaterial.VALUES) {
      helper.assertTrue(english.contains("tip.gate.wires." + material.getTag()), "No wire list for gate " + material.getTag());
    }
    for (String key : new String[]{"tip.gate.wires", "tip.gate.expansions", "gate.action.power.limiter",
      "entity.bcrebornrobotics.robot", "item.blueprint.author",
      "fluid.bcrebornenergy.oil", "fluid.bcrebornenergy.fuel"}) {
      helper.assertTrue(english.contains(key), "Missing key " + key);
    }
    helper.succeed();
  }
}
