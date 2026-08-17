package com.soulsspeedruns.organizer.hotkeys;


import java.awt.Toolkit;
import java.awt.event.KeyEvent;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.jnativehook.GlobalScreen;
import org.jnativehook.NativeHookException;
import org.jnativehook.keyboard.NativeKeyEvent;
import org.jnativehook.keyboard.NativeKeyListener;


/**
 * GlobalKeyboardHook.
 * <p>
 * Registers global hotkeys.
 *
 * @author Kahmul (www.twitch.tv/kahmul78)
 * @date 20 May 2016
 */
public class GlobalKeyboardHook implements NativeKeyListener
{

	private boolean hotkeysEnabled = false;

	// if a modifier key is released, this is used to decide whether the modifier was tied to a previous key combo or not
	private boolean keyComboWasExecuted = false;

	// ignores duplicate hotkey triggers within debounceMillis, caused e.g. by keyboard remapping tools injecting a synthetic key event
	private boolean debounceEnabled = false;
	private int debounceMillis = 50;

	private String lastExecutedKeyText;
	private long lastExecutionTimestamp;


	/**
	 * Registers a global hotkey hook.
	 * 
	 * @throws NativeHookException
	 */
	public GlobalKeyboardHook() throws NativeHookException
	{
		Logger logger = Logger.getLogger(GlobalScreen.class.getPackage().getName());
		logger.setLevel(Level.OFF);
		GlobalScreen.registerNativeHook();
		GlobalScreen.addNativeKeyListener(this);
	}


	/**
	 * Registers the global hotkey hook.
	 */
	public void registerHook()
	{
		try
		{
			GlobalScreen.registerNativeHook();
		}
		catch (NativeHookException e)
		{
			e.printStackTrace();
		}
	}


	/**
	 * Unregisters the global hotkey hook.
	 */
	public void unregisterHook()
	{
		try
		{
			GlobalScreen.unregisterNativeHook();
		}
		catch (NativeHookException e)
		{
			e.printStackTrace();
		}
	}


	/**
	 * Toggles global hotkeys.
	 * 
	 * @param flag True to enable hotkeys, false to disable them
	 */
	public void setHotkeysEnabled(boolean flag)
	{
		hotkeysEnabled = flag;
	}


	/**
	 * Returns whether global hotkeys are enabled.
	 * 
	 * @return whether global hotkeys are enabled
	 */
	public boolean areHotkeysEnabled()
	{
		return hotkeysEnabled;
	}


	/**
	 * Toggles debouncing of duplicate hotkey triggers.
	 *
	 * @param flag True to enable debouncing, false to disable it
	 */
	public void setDebounceEnabled(boolean flag)
	{
		debounceEnabled = flag;
	}


	/**
	 * Returns whether debouncing of duplicate hotkey triggers is enabled.
	 *
	 * @return whether debouncing is enabled
	 */
	public boolean isDebounceEnabled()
	{
		return debounceEnabled;
	}


	/**
	 * Sets the debounce window in milliseconds.
	 *
	 * @param millis the debounce window in milliseconds
	 */
	public void setDebounceMillis(int millis)
	{
		debounceMillis = millis;
	}


	/**
	 * Returns the debounce window in milliseconds.
	 *
	 * @return the debounce window in milliseconds
	 */
	public int getDebounceMillis()
	{
		return debounceMillis;
	}


	@Override
	public void nativeKeyTyped(NativeKeyEvent e)
	{
	}


	@Override
	public void nativeKeyPressed(NativeKeyEvent e)
	{
		keyComboWasExecuted = false;
		int keyCode = e.getKeyCode();
		if (keyCode == NativeKeyEvent.VC_SHIFT_L || keyCode == NativeKeyEvent.VC_SHIFT_R || keyCode == NativeKeyEvent.VC_CONTROL_L
				|| keyCode == NativeKeyEvent.VC_CONTROL_R || keyCode == NativeKeyEvent.VC_ALT_L || keyCode == NativeKeyEvent.VC_ALT_R)
			return;
		executeKeyEvent(e);
	}


	@Override
	public void nativeKeyReleased(NativeKeyEvent e)
	{
		int keyCode = e.getKeyCode();
		if (keyCode == NativeKeyEvent.VC_SHIFT_L || keyCode == NativeKeyEvent.VC_SHIFT_R || keyCode == NativeKeyEvent.VC_CONTROL_L
				|| keyCode == NativeKeyEvent.VC_CONTROL_R || keyCode == NativeKeyEvent.VC_ALT_L || keyCode == NativeKeyEvent.VC_ALT_R)
		{
			// if only modifiers have been held so far and one is released, then execute the action
			if (!keyComboWasExecuted)
				executeKeyEvent(e);
		}
	}


	/**
	 * Executes the action of the hotkey with the same key code as the given KeyEvent.
	 * 
	 * @param e the KeyEvent
	 */
	private void executeKeyEvent(NativeKeyEvent e)
	{
		String keyText = getKeyText(e);
		for (GlobalHotkey hotkey : GlobalHotkey.values())
		{
			if (!hotkeysEnabled && hotkey != GlobalHotkey.GLOBAL_HOTKEY_TOGGLE)
				continue;
			if (keyText.equals(hotkey.getKeyCode()))
			{
				// counts as handled even if debounced, otherwise the modifier-release logic below would re-trigger it
				keyComboWasExecuted = true;
				if (!isDebouncedDuplicate(keyText))
					hotkey.action();
				break;
			}
		}
	}


	/**
	 * Checks whether the given key combination was already executed within the debounce window.
	 *
	 * @param keyText the key combination text
	 * @return whether this trigger is a duplicate and should be ignored
	 */
	private boolean isDebouncedDuplicate(String keyText)
	{
		if (!debounceEnabled)
			return false;

		long now = System.currentTimeMillis();
		boolean duplicate = keyText.equals(lastExecutedKeyText) && (now - lastExecutionTimestamp) < debounceMillis;

		lastExecutedKeyText = keyText;
		lastExecutionTimestamp = now;

		return duplicate;
	}


	/**
	 * Gets the key combination text from the KeyEvent.
	 * 
	 * @param e the KeyEvent
	 * @return the combined text of all pressed keys
	 */
	private String getKeyText(NativeKeyEvent e)
	{
		String modifiers = NativeKeyEvent.getModifiersText(e.getModifiers());
		if (modifiers.length() > 0)
		{
			modifiers = modifiers.replaceAll("\\+", " \\+ ");
			// replace "Shift + Ctrl/Alt" with "Ctrl/Alt + Shift" for compatibility between global hotkeys and base Java hotkeys
			modifiers = modifiers.replaceAll(Toolkit.getProperty("AWT.shift", "Shift") + " \\+ " + Toolkit.getProperty("AWT.control", "Ctrl"),
					Toolkit.getProperty("AWT.control", "Ctrl") + " \\+ " + Toolkit.getProperty("AWT.shift", "Shift"));
			modifiers = modifiers.replaceAll(Toolkit.getProperty("AWT.shift", "Shift") + " \\+ " + Toolkit.getProperty("AWT.alt", "Alt"),
					Toolkit.getProperty("AWT.alt", "alt") + " \\+ " + Toolkit.getProperty("AWT.shift", "Shift"));
			modifiers += " + ";
		}

		String keyText = "";

		// NativeKeyEvent has different keytexts than Java for modifiers, so need to standardize them
		switch (e.getKeyCode())
		{
			case NativeKeyEvent.VC_CONTROL_L:
			case NativeKeyEvent.VC_CONTROL_R:
				keyText = KeyEvent.getKeyText(KeyEvent.VK_CONTROL);
				break;
			case NativeKeyEvent.VC_SHIFT_L:
			case NativeKeyEvent.VC_SHIFT_R:
				keyText = KeyEvent.getKeyText(KeyEvent.VK_SHIFT);
				break;
			case NativeKeyEvent.VC_ALT_L:
			case NativeKeyEvent.VC_ALT_R:
				keyText = KeyEvent.getKeyText(KeyEvent.VK_ALT);
				break;
			default:
				keyText = NativeKeyEvent.getKeyText(e.getKeyCode());
				break;
		}

		return modifiers + keyText;
	}

}
