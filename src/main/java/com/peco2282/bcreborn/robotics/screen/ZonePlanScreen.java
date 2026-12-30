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
package com.peco2282.bcreborn.robotics.screen;

import org.lwjgl.glfw.GLFW;
import net.minecraft.client.gui.screens.Screen;
import java.util.List;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import com.mojang.blaze3d.platform.NativeImage;
import com.peco2282.bcreborn.BCRebornRobotics;
import com.peco2282.bcreborn.common.gui.AdvancedSlot;
import com.peco2282.bcreborn.common.screen.AdvancedInterfaceScreen;
import com.peco2282.bcreborn.robotics.block.entity.ZonePlanBlockEntity;
import com.peco2282.bcreborn.robotics.menu.ZonePlanMenu;
import com.peco2282.bcreborn.robotics.zone.ZoneMapView;
import com.peco2282.bcreborn.robotics.zone.ZonePlan;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.material.MapColor;

/**
 * Port of the original {@code GuiZonePlan}: a map of the area around the planner and sixteen zones, one per colour.
 * <ul>
 *   <li>click a colour to edit its zone;</li>
 *   <li>left drag on the map adds a rectangle to the zone, or removes it with the - tool or shift;</li>
 *   <li>right drag moves the map, a right click centres it there, the mouse wheel and + / - zoom, F5 reloads it;</li>
 *   <li>the FS button and M show the map on the whole screen, M or Esc go back;</li>
 *   <li>the text field names the maps the planner writes.</li>
 * </ul>
 */
public class ZonePlanScreen extends AdvancedInterfaceScreen<ZonePlanMenu> {
  public static final int WINDOWED_MAP_WIDTH = 213;
  public static final int WINDOWED_MAP_HEIGHT = 100;
  private static final int WINDOW_WIDTH = 256;
  private static final int WINDOW_HEIGHT = 228;
  private static final int MAP_X = 8;
  private static final int MAP_Y = 9;

  private static final ResourceLocation TEXTURE = BCRebornRobotics.location("textures/gui/zone_planner_gui.png");
  private final ZonePlanBlockEntity zonePlan;
  /** Null until the first {@link #init()}. */
  private ZoneMapView view;
  private boolean fullscreen;
  /** The tool of the +/- button: whether a drag removes from the zone. */
  private boolean removeTool;
  private final float alpha = 0.8F;
  private DynamicTexture mapTexture;
  private NativeImage mapImage;
  private ResourceLocation mapTextureLocation;
  private DynamicTexture selectionTexture;
  private NativeImage selectionImage;
  private ResourceLocation selectionTextureLocation;
  private AreaSlot colorSelected;
  private EditBox nameField;

  /** Rectangle selection in progress (screen coordinates), or not. */
  private boolean inSelection;
  private boolean clearSelection;
  private double selX1, selY1, selX2, selY2;
  /** Map drag in progress: where it started and how far the map has moved (pixels). */
  private boolean inMove;
  private double moveStartX, moveStartY;
  private int moveOffsetX, moveOffsetY;

  public ZonePlanScreen(ZonePlanMenu menu, Inventory inventory, Component title) {
    super(menu, inventory, title);
    this.imageWidth = WINDOW_WIDTH;
    this.imageHeight = WINDOW_HEIGHT;
    this.inventoryLabelY = Integer.MIN_VALUE;
    this.titleLabelY = Integer.MIN_VALUE;
    this.zonePlan = menu.getTile();
    menu.gui = this;
    menu.currentAreaSelection = new ZonePlan();

    resetNullSlots(16);
    for (int i = 0; i < 4; ++i) {
      for (int j = 0; j < 4; ++j) {
        slots.set(i * 4 + j, new AreaSlot(this, 8 + 18 * i, 146 + 18 * j, DyeColor.values()[i * 4 + j]));
      }
    }
    colorSelected = (AreaSlot) slots.get(0);
  }

  @Override
  protected void init() {
    // In fullscreen the screen is as large as the window, so that nothing (JEI) is drawn beside it.
    this.imageWidth = fullscreen ? width : WINDOW_WIDTH;
    this.imageHeight = fullscreen ? height : WINDOW_HEIGHT;
    super.init();
    boolean first = view == null;
    updateView();
    if (first) {
      menu.loadArea(colorSelected.color.getId());
    }

    int buttonX = fullscreen ? 4 : leftPos + 27;
    int buttonY = fullscreen ? 4 : topPos + 111;
    addRenderableWidget(toolButton(buttonX, buttonY));
    addRenderableWidget(Button.builder(Component.literal("FS"), button -> setFullscreen(!fullscreen))
      .bounds(buttonX + 17, buttonY, 20, 14)
      .tooltip(Tooltip.create(Component.translatable("tip.tool.fullscreen"))).build());

    // The name is kept when the window is resized or the map was fullscreen.
    String name = nameField == null ? zonePlan.mapName : nameField.getValue();
    nameField = new EditBox(font, leftPos + 30, topPos + 127, 190, 12, Component.translatable("gui.bcrebornrobotics.zone_plan.name"));
    nameField.setMaxLength(32);
    nameField.setValue(name);
    nameField.setResponder(menu::setName);
    if (!fullscreen) {
      addRenderableWidget(nameField);
    }
  }

  private Button toolButton(int x, int y) {
    Button tool = Button.builder(toolLabel(), button -> {
      removeTool = !removeTool;
      button.setMessage(toolLabel());
      button.setTooltip(toolTooltip());
    }).bounds(x, y, 15, 14).build();
    tool.setTooltip(toolTooltip());
    return tool;
  }

  private Component toolLabel() {
    return Component.literal(removeTool ? "-" : "+");
  }

  private Tooltip toolTooltip() {
    return Tooltip.create(Component.translatable(removeTool ? "tip.tool.remove" : "tip.tool.add"));
  }

  /** Fits the map to the window (or its place in the GUI); a map of another size needs new textures. */
  private void updateView() {
    ZoneMapView old = view;
    int centerX = old == null ? zonePlan.getBlockPos().getX() : old.getCenterX();
    int centerZ = old == null ? zonePlan.getBlockPos().getZ() : old.getCenterZ();
    float zoom = old == null ? 1.0F : old.getBlocksPerPixel();
    view = fullscreen
      ? ZoneMapView.fullscreen(width, height, centerX, centerZ, zoom)
      : ZoneMapView.windowed(leftPos + MAP_X, topPos + MAP_Y, WINDOWED_MAP_WIDTH, WINDOWED_MAP_HEIGHT, centerX, centerZ, zoom);
    if (old == null || old.width != view.width || old.height != view.height) {
      createMapTextures();
      reloadMap();
    }
  }

  /** Original toFullscreen() / toWindowed(). A stack on the cursor would be out of reach, so it has to be put down first. */
  private void setFullscreen(boolean value) {
    if (value == fullscreen || value && !menu.getCarried().isEmpty()) return;
    fullscreen = value;
    inSelection = false;
    stopMove();
    hoveredSlot = null;
    rebuildWidgets();
  }

  private void stopMove() {
    inMove = false;
    moveOffsetX = 0;
    moveOffsetY = 0;
  }

  @Override
  public void removed() {
    super.removed();
    closeMapTextures();
  }

  /** ABGR, as NativeImage stores pixels. */
  private static int rgba(int r, int g, int b, int a) {
    return a << 24 | b << 16 | g << 8 | r;
  }

  private void createMapTextures() {
    closeMapTextures();

    this.mapImage = new NativeImage(NativeImage.Format.RGBA, view.width, view.height, true);
    this.mapTexture = new DynamicTexture(mapImage);
    this.mapTextureLocation = net.minecraft.client.Minecraft.getInstance().getTextureManager()
      .register("zone_plan_map/" + System.nanoTime(), mapTexture);

    this.selectionImage = new NativeImage(NativeImage.Format.RGBA, view.width, view.height, true);
    this.selectionTexture = new DynamicTexture(selectionImage);
    this.selectionTextureLocation = net.minecraft.client.Minecraft.getInstance().getTextureManager()
      .register("zone_plan_selection/" + System.nanoTime(), selectionTexture);
  }

  private void closeMapTextures() {
    if (mapTextureLocation != null) net.minecraft.client.Minecraft.getInstance().getTextureManager().release(mapTextureLocation);
    if (selectionTextureLocation != null) net.minecraft.client.Minecraft.getInstance().getTextureManager().release(selectionTextureLocation);
    mapTexture = null;
    selectionTexture = null;
    mapImage = null;
    selectionImage = null;
    mapTextureLocation = null;
    selectionTextureLocation = null;
  }

  /** Asks for the map image of the current view and redraws the zone over it. */
  private void reloadMap() {
    clearMap();
    menu.computeMap(view.getCenterX(), view.getCenterZ(), view.width, view.height, view.getBlocksPerPixel());
    refreshSelectedArea();
  }

  @Override
  protected ResourceLocation getMenuTexture() {
    return TEXTURE;
  }

  @Override
  protected void initilaizeLedger(Inventory inventory) {
  }

  @Override
  protected void renderBg(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY) {
    graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
    renderMap(graphics);

    drawBackgroundSlots(graphics, mouseX, mouseY);

    if (colorSelected != null) {
      graphics.blit(TEXTURE, leftPos + colorSelected.x, topPos + colorSelected.y, 0, 228, 16, 16);
    }

    int progress = (int) ((menu.getProgress() / (float) ZonePlanBlockEntity.CRAFT_TIME) * 27);
    graphics.blit(TEXTURE, leftPos + 236, topPos + 27, 16, 228, 8, progress);
  }

  private void renderMap(GuiGraphics graphics) {
    int drawnWidth = view.width * view.pixelSize;
    int drawnHeight = view.height * view.pixelSize;
    graphics.enableScissor(view.left, view.top, view.left + drawnWidth, view.top + drawnHeight);
    for (ResourceLocation texture : new ResourceLocation[]{mapTextureLocation, selectionTextureLocation}) {
      if (texture != null) {
        graphics.blit(texture, view.left + moveOffsetX, view.top + moveOffsetY, drawnWidth, drawnHeight,
          0, 0, view.width, view.height, view.width, view.height);
      }
    }
    if (inSelection) {
      int x1 = (int) Math.min(selX1, selX2);
      int x2 = (int) Math.max(selX1, selX2);
      int y1 = (int) Math.min(selY1, selY2);
      int y2 = (int) Math.max(selY1, selY2);
      int color = clearSelection ? 0x000000 : colorSelected.color.getTextColor();
      graphics.fill(x1, y1, x2 + 1, y2 + 1, ((int) (alpha * 128.0F) << 24) | color);
    }
    graphics.disableScissor();
  }

  @Override
  public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
    if (fullscreen) {
      // Only the map and its buttons: the item slots and the rest of the GUI are not there.
      graphics.fill(0, 0, width, height, 0xFF000000);
      renderMap(graphics);
      for (Renderable widget : renderables) {
        widget.render(graphics, mouseX, mouseY, partialTicks);
      }
    } else {
      super.render(graphics, mouseX, mouseY, partialTicks);
    }
    if (menu.getCarried().isEmpty()) {
      if (!fullscreen && getSlotAtLocation(mouseX, mouseY) != null) {
        drawTooltipForSlotAt(graphics, mouseX, mouseY);
      } else if (view.contains(mouseX, mouseY) && !inSelection && !inMove && getChildAt(mouseX, mouseY).isEmpty()) {
        graphics.renderTooltip(font, Component.literal(view.blockX(mouseX) + ", " + view.blockZ(mouseY)), mouseX, mouseY);
      }
    }
  }

  @Override
  public boolean mouseClicked(double mouseX, double mouseY, int button) {
    if (fullscreen) {
      // The slots of the container are not shown, so its own click handling must not see the click.
      for (GuiEventListener child : List.copyOf(children())) {
        if (child.mouseClicked(mouseX, mouseY, button)) return true;
      }
    }
    if (view.contains(mouseX, mouseY)) {
      // The keys belong to the map again, not to the name field.
      setFocused(null);
      if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && !inMove) {
        inSelection = true;
        clearSelection = removeTool || Screen.hasShiftDown();
        selX1 = selX2 = mouseX;
        selY1 = selY2 = mouseY;
        return true;
      }
      if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT && !inSelection) {
        inMove = true;
        moveStartX = mouseX;
        moveStartY = mouseY;
        return true;
      }
    }
    return fullscreen || super.mouseClicked(mouseX, mouseY, button);
  }

  @Override
  public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
    if (inSelection) {
      selX2 = Math.max(view.left, Math.min(view.left + view.width * view.pixelSize - 1, mouseX));
      selY2 = Math.max(view.top, Math.min(view.top + view.height * view.pixelSize - 1, mouseY));
      return true;
    }
    if (inMove) {
      moveOffsetX = (int) (mouseX - moveStartX);
      moveOffsetY = (int) (mouseY - moveStartY);
      return true;
    }
    return fullscreen || super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
  }

  @Override
  public boolean mouseReleased(double mouseX, double mouseY, int button) {
    if (inSelection && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
      inSelection = false;
      applySelection();
      return true;
    }
    if (inMove && button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
      if (moveOffsetX == 0 && moveOffsetY == 0) {
        view.centerOn(moveStartX, moveStartY);
      } else {
        view.drag(moveOffsetX, moveOffsetY);
      }
      stopMove();
      reloadMap();
      return true;
    }
    return fullscreen || super.mouseReleased(mouseX, mouseY, button);
  }

  @Override
  public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
    if (view.contains(mouseX, mouseY) && delta != 0) {
      zoom(delta > 0);
      return true;
    }
    return super.mouseScrolled(mouseX, mouseY, delta);
  }

  private void zoom(boolean in) {
    if (!inSelection && !inMove && view.zoom(in)) {
      reloadMap();
    }
  }

  /** Original keyTyped(): + and - zoom, M switches to the fullscreen map and back. */
  @Override
  public boolean charTyped(char typed, int modifiers) {
    if (!nameField.isFocused()) {
      switch (typed) {
        case '+' -> zoom(true);
        case '-' -> zoom(false);
        case 'm', 'M' -> setFullscreen(!fullscreen);
        default -> {
          return super.charTyped(typed, modifiers);
        }
      }
      return true;
    }
    return super.charTyped(typed, modifiers);
  }

  @Override
  public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
    // The name field takes every key while it has the focus (the inventory key would close the screen).
    if (nameField != null && nameField.isFocused()) {
      if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
        setFocused(null);
        return true;
      }
      return nameField.keyPressed(keyCode, scanCode, modifiers) || nameField.canConsumeInput();
    }
    if (fullscreen && keyCode == GLFW.GLFW_KEY_ESCAPE) {
      setFullscreen(false);
      return true;
    }
    if (keyCode == GLFW.GLFW_KEY_F5) {
      reloadMap();
      return true;
    }
    return super.keyPressed(keyCode, scanCode, modifiers);
  }

  @Override
  protected void slotClicked(AdvancedSlot slot, int mouseButton) {
    if (!fullscreen && slot instanceof AreaSlot area && area != colorSelected) {
      colorSelected = area;
      menu.currentAreaSelection = new ZonePlan();
      refreshSelectedArea();
      menu.loadArea(area.color.getId());
    }
  }

  /** Original mouseMovedOrUp(): every block column under the rectangle is added to (or removed from) the zone. */
  private void applySelection() {
    if (menu.currentAreaSelection == null) return;
    int[] blocks = view.blocksBetween(selX1, selY1, selX2, selY2);
    menu.paintArea(colorSelected.color.getId(), blocks[0], blocks[1], blocks[2], blocks[3], !clearSelection);
    refreshSelectedArea();
  }

  private void clearMap() {
    if (mapImage == null || mapTexture == null) return;
    mapImage.fillRect(0, 0, view.width, view.height, 0);
    mapTexture.upload();
  }

  public void applyMapImageBytes(int totalPixels, int offset, byte[] data) {
    // An image that was asked for before the map changed its size is of no use any more.
    if (mapImage == null || mapTexture == null || totalPixels != view.width * view.height) {
      return;
    }

    for (int i = 0; i < data.length; ++i) {
      int pixel = offset + i;

      if (pixel < 0 || pixel >= totalPixels) {
        continue;
      }

      int x = pixel % view.width;
      int y = pixel / view.width;

      int color = MapColor.byId(data[i] & 0xFF).col;
      int r = color >> 16 & 255;
      int g = color >> 8 & 255;
      int b = color & 255;

      mapImage.setPixelRGBA(x, y, rgba(r, g, b, 255));
    }

    if (offset + data.length >= totalPixels) {
      mapTexture.upload();
    }
  }

  public void refreshSelectedArea() {
    if (selectionImage == null || selectionTexture == null || colorSelected == null || menu.currentAreaSelection == null) {
      return;
    }

    int color = colorSelected.color.getTextColor();
    int rAdd = color >> 16 & 255;
    int gAdd = color >> 8 & 255;
    int bAdd = color & 255;
    int alphaInt = (int) (alpha * 255.0F);

    int sampleSize = Math.max(1, (int) Math.ceil(view.getBlocksPerPixel()));

    for (int i = 0; i < view.width; ++i) {
      for (int j = 0; j < view.height; ++j) {
        double r = 0;
        double g = 0;
        double b = 0;

        for (int stepi = 0; stepi < sampleSize; ++stepi) {
          for (int stepj = 0; stepj < sampleSize; ++stepj) {
            int x = view.blockXOfPixel(i) + stepi;
            int z = view.blockZOfPixel(j) + stepj;

            if (menu.currentAreaSelection.get(x, z)) {
              r += rAdd;
              g += gAdd;
              b += bAdd;
            }
          }
        }

        r /= sampleSize * sampleSize;
        g /= sampleSize * sampleSize;
        b /= sampleSize * sampleSize;

        if (r != 0 || g != 0 || b != 0) {
          selectionImage.setPixelRGBA(i, j, rgba((int) r, (int) g, (int) b, alphaInt));
        } else {
          selectionImage.setPixelRGBA(i, j, 0);
        }
      }
    }

    selectionTexture.upload();
  }

  private static class AreaSlot extends AdvancedSlot {
    public DyeColor color;

    public AreaSlot(ZonePlanScreen gui, int x, int y, DyeColor iColor) {
      super(gui, x, y);
      this.color = iColor;
    }

    @Override
    public String getDescription() {
      return Component.translatable("color.minecraft." + color.getName()).getString();
    }

    /** Original: the slot shows its colour (EnumColor icon); here a square of the dye colour. */
    @Override
    public void drawSprite(GuiGraphics graphics, int cornerX, int cornerY) {
      graphics.fill(cornerX + x + 1, cornerY + y + 1, cornerX + x + 15, cornerY + y + 15, 0xFF000000 | color.getTextColor());
    }
  }
}
