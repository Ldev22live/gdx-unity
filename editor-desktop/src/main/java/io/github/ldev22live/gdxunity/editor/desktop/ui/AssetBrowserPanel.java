package io.github.ldev22live.gdxunity.editor.desktop.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.ImageButton;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.SelectBox;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.ui.TextTooltip;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.DragAndDrop;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.Scaling;
import io.github.ldev22live.gdxunity.editor.core.EditorState;
import io.github.ldev22live.gdxunity.editor.core.asset.AssetBrowserFilterModel;
import io.github.ldev22live.gdxunity.editor.core.asset.AssetLicences;
import io.github.ldev22live.gdxunity.editor.core.asset.AssetProvenanceDetails;
import io.github.ldev22live.gdxunity.editor.core.asset.V06AssetCategory;
import io.github.ldev22live.gdxunity.engine.core.asset.AssetCatalog;
import io.github.ldev22live.gdxunity.engine.core.asset.AssetMetadata;
import io.github.ldev22live.gdxunity.engine.core.asset.AssetReference;
import io.github.ldev22live.gdxunity.engine.core.asset.AssetService;
import io.github.ldev22live.gdxunity.engine.core.asset.AssetType;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * V06 Environmental Asset Browser (TD-112, V06-001): category tree, responsive Grid / List view toggle, search,
 * asset-type and licence filtering, duplicate suppression, paginated lazy thumbnails, drag-and-drop, interactive 3D
 * model preview, full provenance inspection, and direct Place in Scene / Scatter actions.
 */
public class AssetBrowserPanel extends Table implements Disposable {
    private static final float TREE_WIDTH = 154f;
    /** Width of the type caption in a list row. */
    private static final float TYPE_BADGE_WIDTH = 64f;
    /** Width of the size caption in a list row. */
    private static final float SIZE_BADGE_WIDTH = 72f;
    /** Width of the licence caption in a list row. */
    private static final float LICENCE_BADGE_WIDTH = 84f;
    private static final float THUMBNAIL_SIZE = 22f;
    /** Width of a grid card (UI-MD3 phase 4: larger thumbnails, was 112). */
    private static final float GRID_TILE_WIDTH = 124f;
    /** Thumbnail size in a grid card (was 54). */
    private static final float GRID_THUMB_SIZE = 76f;
    /** Space around a grid card. */
    private static final float GRID_GAP = 3f;
    /** Columns when the grid's width is not known yet (before the first layout). */
    private static final int GRID_COLUMNS = 4;
    /** Width a sub-category is indented by in the tree. */
    private static final float CATEGORY_INDENT = 12f;
    /** Height of a folder or list row. */
    private static final float ROW_HEIGHT = 24f;
    /** Size of the folder icon in a folder row. */
    private static final float FOLDER_ICON_SIZE = 16f;
    /** Narrowest and widest the search field gets. */
    private static final float SEARCH_MIN_WIDTH = 120f;
    private static final float SEARCH_MAX_WIDTH = 240f;
    private static final long THUMBNAIL_MAX_BYTES = 4L * 1024 * 1024;
    private static final int THUMBNAILS_PER_PAGE = 48;
    private static final int MODEL_THUMBNAILS_PER_FRAME = 1;
    private static final int USED_BY_SHOWN = 4;

    private final EditorState editorState;
    private final AssetCatalog catalog;
    private final AssetBrowserFilterModel filterModel;
    private final Skin skin;

    private final Table categoryTreeTable;
    private final Table listTable;
    private final Table breadcrumbBar;
    private final AssetPreviewWidget previewWidget;
    private ModelThumbnails modelThumbnails;
    private SpriteThumbnails spriteThumbnails;
    private final ScrollPane scrollPane;
    private final PanelHeader header;
    private final Label pageLabel;
    private final TextField searchField;
    private final ImageButton viewToggleBtn;
    private final TextButton dedupBtn;
    private int gridColumns = GRID_COLUMNS;
    private final DragAndDrop dragAndDrop;
    private Consumer<AssetReference> onOpen;
    private boolean gridView = true;

    public void setOnOpen(Consumer<AssetReference> onOpen) {
        this.onOpen = onOpen;
    }

    /** Callback triggered by the details pane's Place in Scene button (V06). */
    public void setOnPlaceAsset(Consumer<AssetMetadata> onPlace) {
        previewWidget.setOnPlace(onPlace);
    }

    /** Callback triggered by the details pane's Scatter button (V06). */
    public void setOnScatterAsset(Consumer<AssetMetadata> onScatter) {
        previewWidget.setOnScatter(onScatter);
    }

    public AssetBrowserPanel(EditorState editorState, AssetCatalog catalog, Skin skin) {
        this(editorState, catalog, skin, null);
    }

    public AssetBrowserPanel(EditorState editorState, AssetCatalog catalog, Skin skin, DragAndDrop dragAndDrop) {
        super(skin);
        this.dragAndDrop = dragAndDrop;
        this.editorState = Objects.requireNonNull(editorState, "editorState cannot be null");
        this.catalog = Objects.requireNonNull(catalog, "catalog cannot be null");
        this.filterModel = new AssetBrowserFilterModel(catalog);
        this.filterModel.setHideDuplicates(true);
        this.skin = Objects.requireNonNull(skin, "skin cannot be null");

        setBackground("panel-bg");
        top().left();

        // Header bar (UI-MD3 phase 4): the shared PanelHeader with the count ("<shown> of <total>"), the breadcrumb, search, the type
        // and licence filters, the duplicate filter as a chip and the pages in the middle; Grid/List and Rescan as icons
        this.header = new PanelHeader(skin, "Assets");
        Table middle = header.getMiddle();

        this.breadcrumbBar = new Table(skin);
        middle.add(breadcrumbBar).left().padRight(6);

        this.searchField = new TextField("", skin);
        searchField.setMessageText("Search assets...");
        searchField.addListener(new TextTooltip(
            "Filter by name or facet (type:model, license:cc0, genre:action-rpg).", skin));
        searchField.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                filterModel.setSearchFilter(searchField.getText());
                cancelObsoleteThumbnails();
                rebuildRows();
            }
        });
        middle.add(searchField).growX().minWidth(SEARCH_MIN_WIDTH).maxWidth(SEARCH_MAX_WIDTH).height(22);

        SelectBox<String> typeSelect = new SelectBox<>(skin);
        typeSelect.setItems("All Types", "Model", "Texture", "Material", "Prefab", "Sprite", "Terrain");
        typeSelect.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                String sel = typeSelect.getSelected();
                filterModel.setTypeFilter("All Types".equals(sel) ? null : AssetType.valueOf(sel.toUpperCase(Locale.ROOT)));
                cancelObsoleteThumbnails();
                rebuildRows();
            }
        });
        middle.add(typeSelect).width(96).height(22).padLeft(6);

        SelectBox<String> licenseSelect = new SelectBox<>(skin);
        licenseSelect.setItems("All Licences", "CC0-1.0", "CC-BY-3.0", "ORIGINAL", "UNRECORDED");
        licenseSelect.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                String sel = licenseSelect.getSelected();
                filterModel.setLicenseFilter("All Licences".equals(sel) ? "" : sel);
                cancelObsoleteThumbnails();
                rebuildCategoryTree();
                rebuildRows();
            }
        });
        middle.add(licenseSelect).width(112).height(22).padLeft(4);

        // A filter chip, lit while duplicates are hidden (was a "Dedup" button recoloured in code)
        this.dedupBtn = new TextButton("Hide duplicates", skin, "chip");
        dedupBtn.setChecked(filterModel.isHideDuplicates());
        dedupBtn.addListener(new TextTooltip("Hide duplicate legacy folder copies, keeping canonical licensed assets.", skin));
        dedupBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                filterModel.setHideDuplicates(dedupBtn.isChecked());
                cancelObsoleteThumbnails();
                rebuildCategoryTree();
                rebuildRows();
            }
        });
        middle.add(dedupBtn).height(22).padLeft(6);

        middle.add().expandX();

        ImageButton prevBtn = MomentaryButtons.momentary(new ImageButton(skin, EditorSkinFactory.TOOL_STYLE_PREFIX + "chevron_left"));
        prevBtn.addListener(new TextTooltip("Previous page", skin));
        prevBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                filterModel.setPageIndex(filterModel.getPageIndex() - 1);
                cancelObsoleteThumbnails();
                rebuildRows();
            }
        });
        this.pageLabel = new Label("1/1", skin, "caption");
        ImageButton nextBtn = MomentaryButtons.momentary(new ImageButton(skin, EditorSkinFactory.TOOL_STYLE_PREFIX + "chevron_right"));
        nextBtn.addListener(new TextTooltip("Next page", skin));
        nextBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                filterModel.setPageIndex(filterModel.getPageIndex() + 1);
                cancelObsoleteThumbnails();
                rebuildRows();
            }
        });
        middle.add(prevBtn).size(PanelHeader.ACTION_SIZE).padLeft(6);
        middle.add(pageLabel).padLeft(2).padRight(2);
        middle.add(nextBtn).size(PanelHeader.ACTION_SIZE);

        // One icon that switches the view; it shows the view it switches to
        this.viewToggleBtn = header.addAction("list", "Show as list", () -> setGridView(!gridView));
        header.addAction("refresh", "Rescan the project's assets", this::refreshCatalog);
        add(header).growX().height(PanelHeader.HEIGHT).row();

        // 3-column body: Category Tree | Grid/List | Preview & Provenance
        Table body = new Table(skin);
        body.top().left();

        this.categoryTreeTable = new Table(skin);
        categoryTreeTable.top().left();
        ScrollPane treeScroll = new ScrollPane(categoryTreeTable, skin);
        treeScroll.setFadeScrollBars(false);
        treeScroll.setScrollingDisabled(true, false);
        body.add(treeScroll).width(TREE_WIDTH).growY().pad(3);

        this.listTable = new Table(skin);
        this.listTable.top().left();
        this.scrollPane = new ScrollPane(listTable, skin);
        this.scrollPane.setFadeScrollBars(false);
        this.scrollPane.setFlickScroll(false);
        // Up and down only (UI-MD3 phase 4): rows take the pane's width, so long paths are cut with "..." and the type, size and
        // licence columns stay in view; the grid already reflows to the width
        this.scrollPane.setScrollingDisabled(true, false);
        body.add(scrollPane).grow().pad(3);

        this.previewWidget = new AssetPreviewWidget(skin, catalog, editorState.getAssetService());
        ScrollPane previewScroll = new ScrollPane(previewWidget, skin);
        previewScroll.setFadeScrollBars(false);
        previewScroll.setScrollingDisabled(true, false);
        body.add(previewScroll).width(AssetPreviewWidget.PANE_WIDTH).growY().pad(3);

        add(body).grow().row();

        editorState.addListener(new EditorState.Listener() {
            @Override
            public void onSelectedAssetChanged(AssetReference previousAsset, AssetReference newAsset) {
                syncPreviewToSelection(newAsset);
                rebuildRows();
            }
        });

        refreshCatalog();
    }

    /** Switches between Grid (thumbnail tiles) and List views. */
    public void setGridView(boolean grid) {
        this.gridView = grid;
        viewToggleBtn.setStyle(skin.get(EditorSkinFactory.TOOL_STYLE_PREFIX + (grid ? "list" : "grid"), ImageButton.ImageButtonStyle.class));
        PanelHeader.setTooltip(viewToggleBtn, grid ? "Show as list" : "Show as grid");
        rebuildRows();
    }

    /** Selects a V06 category filter programmatically (also used by testing aids). */
    public void selectCategory(V06AssetCategory category) {
        filterModel.setCategoryFilter(category);
        cancelObsoleteThumbnails();
        rebuildCategoryTree();
        rebuildRows();
    }

    /** Sets the search query text programmatically (also used by testing aids). */
    public void setSearchQuery(String query) {
        String q = query == null ? "" : query;
        searchField.setText(q);
        filterModel.setSearchFilter(q);
        cancelObsoleteThumbnails();
        rebuildRows();
    }

    /** Selects an asset by exact path or trailing filename/contains match and loads its preview & provenance details. */
    public void selectAssetPath(String path) {
        if (path == null || path.isBlank()) {
            return;
        }
        String query = path.trim().toLowerCase(Locale.ROOT).replace('\\', '/');
        AssetMetadata matched = catalog.getAllAssets().stream()
            .filter(m -> m.getPath().toLowerCase(Locale.ROOT).equals(query))
            .findFirst()
            .orElseGet(() -> catalog.getAllAssets().stream()
                .filter(m -> m.getPath().toLowerCase(Locale.ROOT).endsWith("/" + query)
                    || m.getPath().toLowerCase(Locale.ROOT).contains(query))
                .findFirst().orElse(null));
        AssetReference ref = matched != null ? matched.reference() : new AssetReference(path);
        editorState.setSelectedAsset(ref);
        syncPreviewToSelection(ref);
    }

    /** Whether the assets are shown as cards (true) or rows. */
    public boolean isGridView() {
        return gridView;
    }

    /** The panel's header bar (UI-MD3 phase 4). */
    public PanelHeader getHeader() {
        return header;
    }

    /** The number of grid columns that fit {@code width}, at least one. */
    static int columnsFor(float width) {
        if (width <= 0f) {
            return GRID_COLUMNS;
        }
        return Math.max(1, (int) (width / (GRID_TILE_WIDTH + 2f * GRID_GAP)));
    }

    public AssetBrowserFilterModel getFilterModel() {
        return filterModel;
    }

    public void refreshCatalog() {
        catalog.scan();
        filterModel.revalidate();
        cancelObsoleteThumbnails();
        rebuildCategoryTree();
        rebuildRows();
        syncPreviewToSelection(editorState.getSelectedAsset());
    }

    public void onAssetsChanged() {
        filterModel.revalidate();
        rebuildCategoryTree();
        rebuildRows();
    }

    public void showFolder(String path) {
        filterModel.setCategoryFilter(null);
        filterModel.setCurrentFolder(path);
        cancelObsoleteThumbnails();
        rebuildCategoryTree();
        rebuildRows();
    }

    private void cancelObsoleteThumbnails() {
        if (modelThumbnails != null) {
            modelThumbnails.cancelPending();
        }
    }

    private void syncPreviewToSelection(AssetReference selected) {
        if (selected == null) {
            previewWidget.showAsset(null, null);
            return;
        }
        AssetMetadata meta = catalog.getAllAssets().stream()
            .filter(m -> m.reference().equals(selected))
            .findFirst().orElse(null);
        if (meta == null) {
            previewWidget.showAsset(null, null);
            return;
        }
        previewWidget.showAsset(meta, filterModel.getProvenanceDetails().inspect(meta));
    }

    private void rebuildCategoryTree() {
        categoryTreeTable.clear();
        Map<V06AssetCategory, Integer> counts = filterModel.getCategoryCounts();
        V06AssetCategory active = filterModel.getCategoryFilter();
        // UI-MD3 phase 4: the chosen category is tonal (the list's selected look) rather than filled blue, sub-categories are indented
        // rather than blue, and counts are captions
        for (V06AssetCategory top : V06AssetCategory.topLevel()) {
            boolean selected = (top == V06AssetCategory.ALL && active == null) || top == active;
            categoryTreeTable.add(categoryButton(top, counts.getOrDefault(top, 0), selected, 0f)).width(TREE_WIDTH - 10f).height(22)
                .left().padBottom(1).row();
            for (V06AssetCategory child : top.children()) {
                categoryTreeTable.add(categoryButton(child, counts.getOrDefault(child, 0), child == active, CATEGORY_INDENT))
                    .width(TREE_WIDTH - 10f).height(20).left().padBottom(1).row();
            }
        }
    }

    private TextButton categoryButton(V06AssetCategory category, int count, boolean selected, float indent) {
        TextButton button = new TextButton(category.getLabel(), skin, selected ? "card-selected" : "flat");
        button.getLabel().setAlignment(Align.left);
        button.getLabel().setEllipsis(true);
        if (indent == 0f && !selected) {
            button.getLabel().setColor(skin.getColor("text-primary"));
        } else if (!selected) {
            button.getLabel().setColor(skin.getColor("text-secondary"));
        }
        button.getLabelCell().padLeft(indent).growX().minWidth(0f);
        button.add(new Label(Integer.toString(count), skin, "caption")).padRight(4);
        button.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                selectCategory(category);
            }
        });
        return button;
    }

    private void rebuildBreadcrumb() {
        breadcrumbBar.clear();
        // The current place in the primary text colour, the way back in the secondary one (was the accent blue)
        Color current = skin.getColor("text-primary");
        Color back = skin.getColor("text-secondary");
        V06AssetCategory cat = filterModel.getCategoryFilter();
        if (cat != null) {
            if (cat.getParent() != null) {
                breadcrumbBar.add(new Label(cat.getParent().getLabel() + " / ", skin, "muted"));
            }
            Label cur = new Label(cat.getLabel(), skin);
            cur.setColor(current);
            breadcrumbBar.add(cur);
            return;
        }
        StringBuilder path = new StringBuilder();
        List<String> crumbs = filterModel.getBreadcrumb();
        addCrumb("Root", "", crumbs.isEmpty() ? current : back);
        for (int i = 0; i < crumbs.size(); i++) {
            String name = crumbs.get(i);
            path.append(path.length() == 0 ? "" : "/").append(name);
            breadcrumbBar.add(new Label("/", skin, "muted"));
            addCrumb(name, path.toString(), i == crumbs.size() - 1 ? current : back);
        }
    }

    private void addCrumb(String text, String folder, Color color) {
        TextButton crumb = MomentaryButtons.momentary(new TextButton(text, skin, "flat"));
        crumb.getLabel().setColor(color);
        crumb.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                showFolder(folder);
            }
        });
        breadcrumbBar.add(crumb).height(22);
    }

    private void rebuildRows() {
        // Kept even when no cards are made, so act() does not rebuild every frame for an empty page
        gridColumns = columnsFor(scrollPane.getWidth());
        listTable.clear();
        rebuildBreadcrumb();
        List<AssetMetadata> allFiltered = filterModel.getFilteredAssets();
        List<AssetMetadata> pageAssets = filterModel.getPageAssets();
        List<AssetBrowserFilterModel.Folder> folders = filterModel.getSubfolders();
        int total = filterModel.getTotalCount();
        header.setCountText(allFiltered.size() + " of " + total);
        pageLabel.setText((filterModel.getPageIndex() + 1) + "/" + filterModel.getPageCount());

        String classificationError = filterModel.getClassificationError();
        if (classificationError != null) {
            Label warning = new Label(classificationError, skin, "muted");
            warning.setWrap(true);
            listTable.add(warning).growX().left().pad(4).row();
        }

        addFolderRows(folders);
        if (pageAssets.isEmpty() && folders.isEmpty()) {
            String msg = (total == 0)
                ? "No supported assets found in: " + catalog.getRootDir().getPath()
                : "No assets match the current filter.";
            listTable.add(new Label(msg, skin, "muted")).pad(10).left().row();
            return;
        }

        AssetReference currentSelection = editorState.getSelectedAsset();
        if (gridView) {
            buildGridView(pageAssets, currentSelection);
        } else {
            buildListView(pageAssets, currentSelection);
        }
    }

    private void buildGridView(List<AssetMetadata> assets, AssetReference currentSelection) {
        // UI-MD3 phase 4: outlined cards with a larger thumbnail, the name, and "<type> · <licence>" from the asset's records;
        // as many columns as fit the width
        Table grid = new Table(skin);
        grid.top().left();
        int thumbnails = 0;
        int col = 0;
        for (AssetMetadata meta : assets) {
            AssetReference ref = meta.reference();
            boolean isSelected = ref.equals(currentSelection);
            TextButton card = new TextButton("", skin, isSelected ? "card-selected" : "card");
            card.clearChildren();

            TextureRegion thumb = thumbnails < THUMBNAILS_PER_PAGE ? thumbnailOf(meta) : null;
            if (thumb != null) {
                thumbnails++;
                Image img = new Image(thumb);
                img.setScaling(Scaling.fit);
                card.add(img).size(GRID_THUMB_SIZE).center().row();
            } else {
                // No picture yet (or none for this type): say what it is, not a stand-in image
                Label placeholder = new Label(typeLabel(meta.type()), skin, "caption");
                placeholder.setAlignment(Align.center);
                card.add(placeholder).size(GRID_THUMB_SIZE).center().row();
            }

            Label name = new Label(ref.getFileName(), skin);
            name.setAlignment(Align.center);
            name.setEllipsis(true);
            if (isSelected) {
                name.setColor(skin.getColor("on-secondary-container"));
            }
            card.add(name).width(GRID_TILE_WIDTH - 12f).padTop(2f).row();
            Label badges = new Label(typeLabel(meta.type()) + licenceBadge(ref), skin, "caption");
            badges.setAlignment(Align.center);
            badges.setEllipsis(true);
            card.add(badges).width(GRID_TILE_WIDTH - 12f);
            card.addListener(new TextTooltip(ref.getPath(), skin));
            attachAssetInteractions(card, meta);

            grid.add(card).width(GRID_TILE_WIDTH).pad(GRID_GAP).top();
            if (++col % gridColumns == 0) {
                grid.row();
            }
        }
        listTable.add(grid).top().left().row();
    }

    /** "Model", "Texture", ... for a type. */
    static String typeLabel(AssetType type) {
        String name = Objects.requireNonNull(type, "type cannot be null").name().toLowerCase(Locale.ROOT).replace('_', ' ');
        return Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    /** " · CC0" and the like, from the asset's recorded licence; "" when none is recorded. */
    private String licenceBadge(AssetReference ref) {
        String shortLicence = shortLicence(filterModel.getProvenanceDetails().licenseKeyOf(ref.getPath()));
        return shortLicence.isEmpty() ? "" : " · " + shortLicence;
    }

    /** The short licence name a card shows: CC0, CC-BY, Original; "" for none or an unrecorded one. */
    static String shortLicence(String licenceKey) {
        if (licenceKey == null) {
            return "";
        }
        return switch (licenceKey) {
            case "CC0-1.0" -> "CC0";
            case "CC-BY-3.0" -> "CC-BY";
            case "ORIGINAL" -> "Original";
            default -> "";
        };
    }

    private void buildListView(List<AssetMetadata> assets, AssetReference currentSelection) {
        // UI-MD3 phase 4: one row per asset: picture, path, then type, size and licence as captions; the selected row is tonal
        int thumbnails = 0;
        for (AssetMetadata meta : assets) {
            AssetReference ref = meta.reference();
            boolean isSelected = ref.equals(currentSelection);
            TextButton row = new TextButton("", skin, isSelected ? "card-selected" : "flat");
            row.clearChildren();
            row.left();
            TextureRegion thumbnail = thumbnails < THUMBNAILS_PER_PAGE ? thumbnailOf(meta) : null;
            if (thumbnail != null) {
                thumbnails++;
                Image picture = new Image(thumbnail);
                picture.setScaling(Scaling.fit);
                row.add(picture).size(THUMBNAIL_SIZE).padLeft(4).padRight(6);
            } else {
                row.add().size(THUMBNAIL_SIZE).padLeft(4).padRight(6);
            }
            Label path = new Label(ref.getPath(), skin);
            path.setEllipsis(true);
            if (isSelected) {
                path.setColor(skin.getColor("on-secondary-container"));
            }
            row.add(path).growX().minWidth(0f).left();
            row.add(new Label(typeLabel(meta.type()), skin, "caption")).width(TYPE_BADGE_WIDTH).left();
            row.add(new Label(String.format(Locale.US, "%.1f KB", meta.fileSizeBytes() / 1024.0f), skin, "caption"))
                .width(SIZE_BADGE_WIDTH).left();
            String lic = filterModel.getProvenanceDetails().licenseKeyOf(ref.getPath());
            row.add(new Label(lic == null ? "" : lic, skin, "caption")).width(LICENCE_BADGE_WIDTH).left().padRight(4);
            attachAssetInteractions(row, meta);
            // minWidth 0: a button reports its preferred width as its minimum, which would keep a long path from being cut
            listTable.add(row).growX().minWidth(0f).height(ROW_HEIGHT).padBottom(1).row();
        }
    }

    private void attachAssetInteractions(TextButton button, AssetMetadata meta) {
        AssetReference ref = meta.reference();
        button.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                editorState.setSelectedAsset(ref);
                editorState.setStatusMessage("Selected asset: " + ref.getPath() + " (" + usedBy(ref) + "; "
                    + AssetLicences.describe(catalog.getRootDir(), ref.getPath()) + ")", false);
            }
        });
        button.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                if (getTapCount() == 2 && onOpen != null) {
                    onOpen.accept(ref);
                }
            }
        });
        if (dragAndDrop != null) {
            dragAndDrop.addSource(new DragAndDrop.Source(button) {
                @Override
                public DragAndDrop.Payload dragStart(InputEvent event, float x, float y, int pointer) {
                    DragAndDrop.Payload payload = new DragAndDrop.Payload();
                    payload.setObject(ref);
                    payload.setDragActor(new Label("  " + ref.getFileName(), skin));
                    return payload;
                }
            });
        }
    }

    private String usedBy(AssetReference ref) {
        try {
            List<String> users = io.github.ldev22live.gdxunity.editor.core.asset.AssetUsages.usersOf(catalog.getRootDir(), ref.getPath());
            if (users.isEmpty()) {
                return "used by nothing in this project";
            }
            int shown = Math.min(users.size(), USED_BY_SHOWN);
            return "used by " + users.size() + ": " + String.join(", ", users.subList(0, shown)) + (users.size() > shown ? ", ..." : "");
        } catch (java.io.IOException e) {
            return "could not find what uses it: " + e.getMessage();
        }
    }

    private void addFolderRows(List<AssetBrowserFilterModel.Folder> folders) {
        // UI-MD3 phase 4: folder rows with a folder icon and the count as a caption (were "[FOLDER]  name  (n)")
        if (!filterModel.getCurrentFolder().isEmpty() && filterModel.getCategoryFilter() == null && filterModel.getSearchFilter().isEmpty()) {
            TextButton up = folderRow("chevron_left", "Up one folder", "");
            up.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    filterModel.up();
                    rebuildRows();
                }
            });
            listTable.add(up).growX().minWidth(0f).height(ROW_HEIGHT).padBottom(1).row();
        }
        for (AssetBrowserFilterModel.Folder folder : folders) {
            TextButton open = folderRow("folder", folder.name(), Integer.toString(folder.assetCount()));
            open.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    showFolder(folder.path());
                }
            });
            listTable.add(open).growX().minWidth(0f).height(ROW_HEIGHT).padBottom(1).row();
        }
    }

    /** A clickable row: an icon from the skin's tool icons, the name, and a caption at the right. */
    private TextButton folderRow(String icon, String name, String caption) {
        TextButton row = MomentaryButtons.momentary(new TextButton(name, skin, "flat"));
        Label label = row.getLabel();
        label.setAlignment(Align.left);
        row.clearChildren();
        Image picture = new Image(skin.get(EditorSkinFactory.TOOL_STYLE_PREFIX + icon, ImageButton.ImageButtonStyle.class).imageUp);
        picture.setColor(skin.getColor("text-secondary"));
        row.add(picture).size(FOLDER_ICON_SIZE).padLeft(6).padRight(8);
        row.add(label).growX().left();
        row.add(new Label(caption, skin, "caption")).padRight(8);
        return row;
    }

    private TextureRegion thumbnailOf(AssetMetadata meta) {
        if (meta.type() == AssetType.MODEL) {
            return modelThumbnails != null ? modelThumbnails.get(meta) : null;
        }
        if (meta.type() == AssetType.SPRITE) {
            return spriteThumbnails != null ? spriteThumbnails.get(meta) : null;
        }
        AssetService service = editorState.getAssetService();
        if (service == null || meta.type() != AssetType.TEXTURE || meta.fileSizeBytes() > THUMBNAIL_MAX_BYTES) {
            return null;
        }
        Texture texture = service.loadTexture(meta.reference());
        return texture != null ? new TextureRegion(texture) : null;
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        if (modelThumbnails != null && modelThumbnails.renderPending(MODEL_THUMBNAILS_PER_FRAME)) {
            rebuildRows();
        } else if (gridView && columnsFor(scrollPane.getWidth()) != gridColumns) {
            // The panel was resized (or laid out for the first time): reflow the cards
            rebuildRows();
        }
    }

    public void setSpriteThumbnails(SpriteThumbnails spriteThumbnails) {
        this.spriteThumbnails = spriteThumbnails;
        rebuildRows();
    }

    public void setModelThumbnails(ModelThumbnails modelThumbnails) {
        this.modelThumbnails = modelThumbnails;
        rebuildRows();
    }

    @Override
    public void dispose() {
        previewWidget.dispose();
    }
}
