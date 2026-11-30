package org.entos.fairlight.render;

/** A finished picture on the world-anchored pixel grid: colour and aux, with aux 0 where empty. */
public record Sprite(int x0, int y0, int w, int h, int[] color, int[] aux) { }
