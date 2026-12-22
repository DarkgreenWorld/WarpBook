/**
 * @author Panicnot42, FerreusVeritas, MelonVRneu, ArcAnc, DarkgreenWorld
 * Copyright (c) 2014-2026
 * <p>
 * This code is licensed under "GPL-v3.0-only"
 * Details can be found in the license file in the root folder of this project
 */
package com.panicnot42.warp_book.content.core;

public enum WarpColors
{
	EMPTY(0xFFFFFFFF, 0xFFFFFFFF),
	UNBOUND(0xFFC3C36A, 0xFFC3C36A),//The default tawny color of a warp page
	BOUND(0xFF098C76, 0xFF6CF4DC),//The color of an ender pearl
	PLAYER(0xFF8e0000, 0xFFE13232),//Red color.. blood maybe?
	HYPER(0xFF09AA38, 0xFF53FF41),//Hyper Green
	DEATHLY(0xFF131313, 0xFF686868),//Near Black
	LEATHER(0xFF654b17, 0xFF654b17),//The color of vanilla books
	POTION(0xFF349988, 0xFF349988);//The color of the potion of warping
	
	private final int	color;
	private final int	specColor;
	
	WarpColors(int color, int specColor)
	{
		this.color = color;
		this.specColor = specColor;
	}
	
	public int getColor() {
		return color;
	}

	public int getSpecColor() {
		return specColor;
	}
}
