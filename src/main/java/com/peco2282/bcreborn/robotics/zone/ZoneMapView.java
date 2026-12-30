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
package com.peco2282.bcreborn.robotics.zone;

import com.peco2282.bcreborn.common.packet.c2s.RequestZonePlanComputeMapPacket;

/**
 * The part of the world the Zone Planner's map shows, and where on the screen it is: the arithmetic of the original
 * {@code GuiZonePlan} without anything of the client, for the windowed and the fullscreen map.
 */
public final class ZoneMapView {
  /** Original: the fullscreen map does not zoom out as far as the windowed one. */
  public static final float MAX_FULLSCREEN_BLOCKS_PER_PIXEL = 4.0F;

  public final int left, top;
  /** Size of the map image. */
  public final int width, height;
  /** Screen pixels per map pixel: more than 1 when the screen is larger than the largest map the server draws. */
  public final int pixelSize;
  private final float maxBlocksPerPixel;
  private int centerX, centerZ;
  private float blocksPerPixel;

  private ZoneMapView(int left, int top, int screenWidth, int screenHeight, float maxBlocksPerPixel,
                      int centerX, int centerZ, float blocksPerPixel) {
    this.left = left;
    this.top = top;
    this.pixelSize = Math.max(1, ceilDiv(Math.max(screenWidth, screenHeight), RequestZonePlanComputeMapPacket.MAX_SIZE));
    this.width = Math.max(1, ceilDiv(screenWidth, pixelSize));
    this.height = Math.max(1, ceilDiv(screenHeight, pixelSize));
    this.maxBlocksPerPixel = maxBlocksPerPixel;
    this.centerX = centerX;
    this.centerZ = centerZ;
    this.blocksPerPixel = Math.min(blocksPerPixel, maxBlocksPerPixel);
  }

  public static ZoneMapView windowed(int left, int top, int width, int height, int centerX, int centerZ, float blocksPerPixel) {
    return new ZoneMapView(left, top, width, height, RequestZonePlanComputeMapPacket.MAX_BLOCKS_PER_PIXEL,
      centerX, centerZ, blocksPerPixel);
  }

  public static ZoneMapView fullscreen(int width, int height, int centerX, int centerZ, float blocksPerPixel) {
    return new ZoneMapView(0, 0, width, height, MAX_FULLSCREEN_BLOCKS_PER_PIXEL, centerX, centerZ, blocksPerPixel);
  }

  private static int ceilDiv(int a, int b) {
    return (a + b - 1) / b;
  }

  public int getCenterX() {
    return centerX;
  }

  public int getCenterZ() {
    return centerZ;
  }

  public float getBlocksPerPixel() {
    return blocksPerPixel;
  }

  public boolean contains(double mouseX, double mouseY) {
    return mouseX >= left && mouseX < left + width * pixelSize && mouseY >= top && mouseY < top + height * pixelSize;
  }

  private int pixelX(double mouseX) {
    return Math.max(0, Math.min(width - 1, (int) Math.floor((mouseX - left) / pixelSize)));
  }

  private int pixelY(double mouseY) {
    return Math.max(0, Math.min(height - 1, (int) Math.floor((mouseY - top) / pixelSize)));
  }

  /** The first block column of a column of the map image (original: centred on the view). */
  public int blockXOfPixel(int pixel) {
    return Math.round(Math.round(centerX - width * blocksPerPixel / 2.0F) + pixel * blocksPerPixel);
  }

  public int blockZOfPixel(int pixel) {
    return Math.round(Math.round(centerZ - height * blocksPerPixel / 2.0F) + pixel * blocksPerPixel);
  }

  public int blockX(double mouseX) {
    return blockXOfPixel(pixelX(mouseX));
  }

  public int blockZ(double mouseY) {
    return blockZOfPixel(pixelY(mouseY));
  }

  /** {x1, z1, x2, z2}: every block column under the rectangle between two points of the screen. */
  public int[] blocksBetween(double x1, double y1, double x2, double y2) {
    int bx1 = blockX(Math.min(x1, x2));
    int bz1 = blockZ(Math.min(y1, y2));
    int bx2 = blockXOfPixel(pixelX(Math.max(x1, x2)) + 1) - 1;
    int bz2 = blockZOfPixel(pixelY(Math.max(y1, y2)) + 1) - 1;
    return new int[]{bx1, bz1, Math.max(bx1, bx2), Math.max(bz1, bz2)};
  }

  /** Moves the map with the mouse by a distance on the screen. */
  public void drag(int screenX, int screenY) {
    centerX -= Math.round((float) screenX / pixelSize * blocksPerPixel);
    centerZ -= Math.round((float) screenY / pixelSize * blocksPerPixel);
  }

  /** Original right click: the clicked block column becomes the centre. */
  public void centerOn(double mouseX, double mouseY) {
    int x = blockX(mouseX);
    int z = blockZ(mouseY);
    centerX = x;
    centerZ = z;
  }

  /** One step of the original zoom: 0.125, 0.25, 0.5, 1, 2, 3 ... blocks per pixel. False at the end of the range. */
  public boolean zoom(boolean in) {
    float next;
    if (in) {
      next = blocksPerPixel > 1.0F ? blocksPerPixel - 1.0F : blocksPerPixel / 2.0F;
    } else {
      next = blocksPerPixel >= 1.0F ? blocksPerPixel + 1.0F : blocksPerPixel * 2.0F;
    }
    if (next < RequestZonePlanComputeMapPacket.MIN_BLOCKS_PER_PIXEL || next > maxBlocksPerPixel) return false;
    blocksPerPixel = next;
    return true;
  }
}
