/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * Copyright (c) 2026 Breno Xavier
 */

package dev.xavier.stein.minimap;

import dev.xavier.stein.loader.api.Hud;
import dev.xavier.stein.loader.api.Log;
import dev.xavier.stein.loader.api.ModContext;
import dev.xavier.stein.loader.api.Option;
import dev.xavier.stein.loader.api.Page;
import dev.xavier.stein.loader.api.SteinMod;
import dev.xavier.stein.loader.api.event.ClientTick;
import dev.xavier.stein.loader.api.event.Events;
import dev.xavier.stein.loader.api.event.GameStarted;
import dev.xavier.stein.loader.api.event.ResourcesReloaded;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** The minimap: an element of the HUD grid, moved and configured in the grid's editor. */
public final class SteinMinimap implements SteinMod {

    private final ModContext ctx = ModContext.of(this);
    private final Log log = ctx.log();
    private MinimapConfig config = new MinimapConfig();
    private File configFile;
    private Minimap minimap;

    /** Changes when cached texts may be stale: a resource reload, and once a second. */
    int textEpoch;

    private int ticks;

    /** Registers the mod's listeners. */
    public SteinMinimap() {
        Events.on(GameStarted.class, e -> start());
        Events.on(ResourcesReloaded.class, e -> resourcesReloaded());
        Events.on(
                ClientTick.End.class,
                e -> {
                    if (++ticks % 20 == 0) {
                        textEpoch++;
                    }
                });
    }

    Log log() {
        return log;
    }

    /** A new resource pack: the minimap takes its colors again. */
    private void resourcesReloaded() {
        textEpoch++;
        if (minimap != null) {
            minimap.resourcesReloaded();
        }
    }

    private void start() {
        configFile = ctx.configFile();
        config = MinimapConfigFile.load(configFile, log);
        // Written at once: from here on this file is the one that counts.
        save();
        minimap = new Minimap(config, this);
        Hud.register(minimap);
        log.info("started (" + configFile + ")");
    }

    void save() {
        if (configFile != null) {
            MinimapConfigFile.save(config, configFile, log);
        }
    }

    /**
     * The mod's page in the Panel: the map's options (the same as in the grid editor) and a
     * "Restore defaults" for all of them. Where the map sits and its size on screen stay the grid
     * editor's.
     */
    @Override
    public void onPage(Page page) {
        if (minimap == null) {
            return;
        }
        page.icon("pin");
        page.section(T.tr("section.map"));
        List<Option> options = new ArrayList<>();
        minimap.options(options, this::save);
        for (Option o : options) {
            page.option(o);
        }
        page.restore(
                () -> {
                    minimap.restoreOptions();
                    save();
                });
    }

    /** Configure, on the Stein Loader menu: the grid editor, returning to the menu. */
    @Override
    public Object configScreen(Object parent) {
        return Hud.editorScreen(parent);
    }
}
