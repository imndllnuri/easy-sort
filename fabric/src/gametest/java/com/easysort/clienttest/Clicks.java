package com.easysort.clienttest;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.Screen;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Real mouse clicks for the client tests. A click is a cursor move and a button press on the
 * real (virtual) window, the same as a player's hand, not a call into the screen.
 */
final class Clicks {

	// The game's own numbers: this Minecraft version uses SDL buttons, where left is 1, not 0.
	static final int LEFT = InputConstants.MOUSE_BUTTON_LEFT;
	static final int RIGHT = InputConstants.MOUSE_BUTTON_RIGHT;

	private Clicks() {
	}

	/** Moves the cursor to a point in GUI coordinates (what the screen code uses) and clicks. */
	static void clickGui(ClientGameTestContext context, double guiX, double guiY, int button) {
		double scale = context.computeOnClient(client -> (double) client.getWindow().getGuiScale());
		context.getInput().setCursorPos(guiX * scale, guiY * scale);
		context.waitTick();
		context.getInput().pressMouse(button);
		context.waitTick();
	}

	static Screen screen(ClientGameTestContext context) {
		return context.computeOnClient(client -> client.gui.screen());
	}

	/** Reads a field, private or not, from the object or a parent class. */
	static Object field(Object target, String name) {
		for (Class<?> type = target.getClass(); type != null; type = type.getSuperclass()) {
			try {
				Field field = type.getDeclaredField(name);
				field.setAccessible(true);
				return field.get(target);
			} catch (NoSuchFieldException ignored) {
				// Try the parent.
			} catch (IllegalAccessException e) {
				throw new AssertionError(e);
			}
		}
		throw new AssertionError("No field '" + name + "' on " + target.getClass());
	}

	/** Calls a method by name and argument count, private or not. Screen layout is private on purpose. */
	static Object call(Object target, String name, Object... args) {
		for (Class<?> type = target.getClass(); type != null; type = type.getSuperclass()) {
			for (Method method : type.getDeclaredMethods()) {
				if (method.getName().equals(name) && method.getParameterCount() == args.length) {
					try {
						method.setAccessible(true);
						return method.invoke(target, args);
					} catch (ReflectiveOperationException e) {
						throw new AssertionError(e);
					}
				}
			}
		}
		throw new AssertionError("No method '" + name + "' on " + target.getClass());
	}

	static int intCall(Object target, String name, Object... args) {
		return (Integer) call(target, name, args);
	}
}
