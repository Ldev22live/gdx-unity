package io.github.ldev22live.gdxunity.editor.desktop.ui;

import io.github.ldev22live.gdxunity.engine.core.asset.AssetType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** UI-MD3 phase 4: the asset browser's card grid reflows to the width, and its badges come from the asset's type and licence. */
class AssetBrowserPanelLayoutTest {

    @Test
    void shouldFitAsManyCardColumnsAsTheWidthAllows() {
        // A card is 124 wide with 3 on each side: 130 per column
        assertEquals(1, AssetBrowserPanel.columnsFor(100f), "at least one column");
        assertEquals(4, AssetBrowserPanel.columnsFor(560f));
        assertEquals(7, AssetBrowserPanel.columnsFor(940f), "a wide panel at 1920x1080 shows more than the old fixed 4");
        assertEquals(4, AssetBrowserPanel.columnsFor(0f), "before the first layout: the old default");
    }

    @Test
    void shouldNameTheTypeInSentenceCase() {
        assertEquals("Model", AssetBrowserPanel.typeLabel(AssetType.MODEL));
        assertEquals("Texture", AssetBrowserPanel.typeLabel(AssetType.TEXTURE));
    }

    @Test
    void shouldShortenOnlyRecordedLicences() {
        assertEquals("CC0", AssetBrowserPanel.shortLicence("CC0-1.0"));
        assertEquals("CC-BY", AssetBrowserPanel.shortLicence("CC-BY-3.0"));
        assertEquals("Original", AssetBrowserPanel.shortLicence("ORIGINAL"));
        assertEquals("", AssetBrowserPanel.shortLicence("UNRECORDED"), "no badge claims a licence that is not recorded");
        assertEquals("", AssetBrowserPanel.shortLicence(null));
    }
}
