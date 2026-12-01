/*
 * 9Lite RT4 client adapter (not RuneLite code).
 *
 * Implements the parts of net.runelite.api.Client that the shell calls and
 * returns defaults for everything else, so the vendored ClientUI can be proven
 * before the game is attached. Phase 3 step 3b replaces the defaults with RT4
 * state.
 */
package net.runelite.client.rt4;

import java.applet.Applet;
import java.awt.BorderLayout;
import java.awt.Canvas;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Frame;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Point;
import rt4.GameShell;
import rt4.Mouse;
import rt4.PlayerList;

public class Rt4ClientAdapter extends JPanel implements Client
{
	private static final long START_TIMEOUT_MILLIS = 60_000L;

	private Applet gameHost;

	public Rt4ClientAdapter()
	{
		setLayout(new BorderLayout());
		setBackground(Color.BLACK);
		setPreferredSize(new Dimension(765, 503));
		setSize(765, 503);

		addComponentListener(new ComponentAdapter()
		{
			@Override
			public void componentResized(ComponentEvent event)
			{
				sizeGame(SwingUtilities.getRoot(Rt4ClientAdapter.this));
			}
		});
	}

	/**
	 * Starts the RT4 client and moves its game canvas into this panel. RT4 first
	 * creates its own frame; that frame is disposed once the canvas exists.
	 */
	public void startGame() throws Exception
	{
		Thread starter = new Thread(
			() -> rt4.client.main(new String[]{"1", "live", "english", "game0"}),
			"rt4-start");
		starter.setDaemon(true);
		starter.start();

		long deadline = System.currentTimeMillis() + START_TIMEOUT_MILLIS;
		while (GameShell.canvas == null || GameShell.signLink == null)
		{
			if (System.currentTimeMillis() > deadline)
			{
				throw new IllegalStateException("RT4 did not create a game canvas in time");
			}
			Thread.sleep(100L);
		}

		SwingUtilities.invokeAndWait(this::mountGameCanvas);
	}

	private void mountGameCanvas()
	{
		Canvas canvas = GameShell.canvas;
		Frame frame = GameShell.frame;

		gameHost = new Applet();
		gameHost.setLayout(null);
		gameHost.setBackground(Color.BLACK);
		add(gameHost, BorderLayout.CENTER);

		if (frame != null)
		{
			frame.remove(canvas);
			frame.dispose();
		}

		GameShell.frame = null;
		GameShell.signLink.applet = gameHost;
		gameHost.add(canvas);
		canvas.setLocation(0, 0);
		canvas.setSize(getWidth(), getHeight());
		gameHost.setSize(getWidth(), getHeight());
		revalidate();
	}

	private void sizeGame(java.awt.Component root) {
		if (Boolean.getBoolean("9lite.debugLayout"))
		{
			java.awt.Window window = SwingUtilities.getWindowAncestor(this);
			System.out.println("layout adapter=" + getWidth() + "x" + getHeight()
				+ " parent=" + (getParent() == null ? "null" : getParent().getWidth() + "x" + getParent().getHeight())
				+ " canvas=" + (GameShell.canvas == null ? "null" : GameShell.canvas.getWidth() + "x" + GameShell.canvas.getHeight())
				+ " window=" + (window == null ? "null" : window.getWidth() + "x" + window.getHeight()));
		}
		if (gameHost != null)
		{
			gameHost.setSize(getWidth(), getHeight());
		}
		// RT4's SD fixed mode pins the canvas to 765x503 in DisplayMode, so the
		// shell must not resize it: in fixed mode the game stays at its classic
		// size and the window area around it is black, exactly like RuneLite.
		// Resizable SD (the in-game SD/HD buttons and ToggleResizableSD) and HD
		// are what make the canvas fill the window.
	}

	@Override public GameState getGameState() { return PlayerList.self != null ? GameState.LOGGED_IN : GameState.LOGIN_SCREEN; }
	@Override public Dimension getRealDimensions() { return GameShell.canvas == null ? getSize() : GameShell.canvas.getSize(); }
	@Override public Point getMouseCanvasPosition() { return new Point(Mouse.currentMouseX, Mouse.currentMouseY); }
	@Override public int getViewportXOffset() { return 0; }
	@Override public int getViewportYOffset() { return 0; }
	@Override public String getLauncherDisplayName() { return localPlayerName(); }
	@Override public Canvas getCanvas() { return GameShell.canvas; }
	@Override public void setConfiguration(net.runelite.api.ClientConfiguration p0) { }
	@Override public void initialize() { }
	@Override public long getAccountHash() { return 0L; }
	@Override public Thread getClientThread() { return Thread.currentThread(); }
	@Override public boolean isClientThread() { return true; }
	@Override public void resizeCanvas() { }
	@Override public void unblockStartup() { }
	@Override public net.runelite.api.hooks.Callbacks getCallbacks() { return null;
	}
	@Override public net.runelite.api.hooks.DrawCallbacks getDrawCallbacks() { return null;
	}
	@Override public void setDrawCallbacks(net.runelite.api.hooks.DrawCallbacks p0) {
	}
	@Override public java.lang.String getBuildID() { return null;
	}
	@Override public int getEnvironment() { return 0;
	}
	@Override public int getBoostedSkillLevel(net.runelite.api.Skill p0) { return 0;
	}
	@Override public int getRealSkillLevel(net.runelite.api.Skill p0) { return 0;
	}
	@Override public int getTotalLevel() { return 0;
	}
	@Override public net.runelite.api.MessageNode addChatMessage(net.runelite.api.ChatMessageType p0, java.lang.String p1, java.lang.String p2, java.lang.String p3) { return null;
	}
	@Override public net.runelite.api.MessageNode addChatMessage(net.runelite.api.ChatMessageType p0, java.lang.String p1, java.lang.String p2, java.lang.String p3, boolean p4) { return null;
	}
	@Override public void setGameState(net.runelite.api.GameState p0) {
	}
	@Override public void stopNow() {
	}
	@Override public java.lang.String getUsername() { return null;
	}
	@Override public void setUsername(java.lang.String p0) {
	}
	@Override public void setPassword(java.lang.String p0) {
	}
	@Override public void setOtp(java.lang.String p0) {
	}
	@Override public int getCurrentLoginField() { return 0;
	}
	@Override public int getLoginIndex() { return 0;
	}
	@Override public net.runelite.api.vars.AccountType getAccountType() { return null;
	}
	@Override public int getFPS() { return 0;
	}
	@Override public int getCameraX() { return 0;
	}
	@Override public float getCameraFpX() { return 0;
	}
	@Override public int getCameraY() { return 0;
	}
	@Override public float getCameraFpY() { return 0;
	}
	@Override public int getCameraZ() { return 0;
	}
	@Override public float getCameraFpZ() { return 0;
	}
	@Override public int getCameraPitch() { return 0;
	}
	@Override public float getCameraFpPitch() { return 0;
	}
	@Override public int getCameraYaw() { return 0;
	}
	@Override public float getCameraFpYaw() { return 0;
	}
	@Override public int getWorld() { return 0;
	}
	@Override public int getCanvasHeight() { return 0;
	}
	@Override public int getCanvasWidth() { return 0;
	}
	@Override public int getViewportHeight() { return 0;
	}
	@Override public int getViewportWidth() { return 0;
	}
	@Override public int getScale() { return 0;
	}
	@Override public net.runelite.api.Player getLocalPlayer()
	{
		final String name = localPlayerName();
		if (name == null)
		{
			return null;
		}
		// The shell only asks the local player for its display name (the window
		// title), so a proxy is enough; a full entity adapter is not needed yet.
		return (net.runelite.api.Player) java.lang.reflect.Proxy.newProxyInstance(
			Rt4ClientAdapter.class.getClassLoader(),
			new Class<?>[]{net.runelite.api.Player.class},
			(proxy, method, args) ->
			{
				switch (method.getName())
				{
					case "getName":
						return name;
					case "toString":
						return "Rt4LocalPlayer(" + name + ")";
					case "hashCode":
						return System.identityHashCode(proxy);
					case "equals":
						return proxy == args[0];
				}
				final Class<?> returnType = method.getReturnType();
				if (returnType == boolean.class) return Boolean.FALSE;
				if (returnType == byte.class) return (byte) 0;
				if (returnType == short.class) return (short) 0;
				if (returnType == int.class) return 0;
				if (returnType == long.class) return 0L;
				if (returnType == float.class) return 0f;
				if (returnType == double.class) return 0d;
				if (returnType == char.class) return (char) 0;
				return null;
			});
	}

	/**
	 * The player's own name, which RT4 derives from the login name when the
	 * player enters the world ({@code Player.username} is already title-cased).
	 * Null before login and after logout, which is what the title bar wants.
	 */
	private static String localPlayerName()
	{
		final rt4.Player self = PlayerList.self;
		if (self == null)
		{
			return null;
		}
		// The login name is the one the session was started with, so it is never
		// the name from an earlier session the way the player's own appearance
		// (Player.username) can still be while the first packet is in flight.
		final String login = rt4.Player.usernameInput == null ? ""
			: rt4.Player.usernameInput.toTitleCase().toString().trim();
		if (!login.isEmpty())
		{
			return login;
		}
		final String username = self.username == null ? "" : self.username.toString().trim();
		return username.isEmpty() ? null : username;
	}
	@Override public net.runelite.api.NPC getFollower() { return null;
	}
	@Override public net.runelite.api.ItemComposition getItemDefinition(int p0) { return null;
	}
	@Override public net.runelite.api.SpritePixels createItemSprite(int p0, int p1, int p2, int p3, int p4, boolean p5, int p6) { return null;
	}
	@Override public net.runelite.api.NodeCache getItemModelCache() { return null;
	}
	@Override public net.runelite.api.NodeCache getItemSpriteCache() { return null;
	}
	@Override public net.runelite.api.SpritePixels[] getSprites(net.runelite.api.IndexDataBase p0, int p1, int p2) { return null;
	}
	@Override public net.runelite.api.IndexDataBase getIndexSprites() { return null;
	}
	@Override public net.runelite.api.IndexDataBase getIndexScripts() { return null;
	}
	@Override public net.runelite.api.IndexDataBase getIndexConfig() { return null;
	}
	@Override public net.runelite.api.IndexDataBase getIndex(int p0) { return null;
	}
	@Override public int getMouseCurrentButton() { return 0;
	}
	@Override public boolean isDraggingWidget() { return false;
	}
	@Override public net.runelite.api.widgets.Widget getDraggedWidget() { return null;
	}
	@Override public net.runelite.api.widgets.Widget getDraggedOnWidget() { return null;
	}
	@Override public void setDraggedOnWidget(net.runelite.api.widgets.Widget p0) {
	}
	@Override public int getDragTime() { return 0;
	}
	@Override public int getTopLevelInterfaceId() { return 0;
	}
	@Override public net.runelite.api.widgets.Widget[] getWidgetRoots() { return null;
	}
	@Override public net.runelite.api.widgets.Widget getWidget(net.runelite.api.widgets.WidgetInfo p0) { return null;
	}
	@Override public net.runelite.api.widgets.Widget getWidget(int p0, int p1) { return null;
	}
	@Override public net.runelite.api.widgets.Widget getWidget(int p0) { return null;
	}
	@Override public int getEnergy() { return 0;
	}
	@Override public int getWeight() { return 0;
	}
	@Override public java.lang.String[] getPlayerOptions() { return null;
	}
	@Override public boolean[] getPlayerOptionsPriorities() { return null;
	}
	@Override public int[] getPlayerMenuTypes() { return null;
	}
	@Override public net.runelite.api.World[] getWorldList() { return null;
	}
	@Override public net.runelite.api.Menu getMenu() { return null;
	}
	@Override public net.runelite.api.MenuEntry createMenuEntry(int p0) { return null;
	}
	@Override public net.runelite.api.MenuEntry[] getMenuEntries() { return null;
	}
	@Override public void setMenuEntries(net.runelite.api.MenuEntry[] p0) {
	}
	@Override public boolean isMouseoverTextEnabled() { return false;
	}
	@Override public void setMouseoverTextEnabled(boolean p0) {
	}
	@Override public boolean isMenuOpen() { return false;
	}
	@Override public boolean isMenuScrollable() { return false;
	}
	@Override public int getMenuScroll() { return 0;
	}
	@Override public void setMenuScroll(int p0) {
	}
	@Override public int getMenuX() { return 0;
	}
	@Override public int getMenuY() { return 0;
	}
	@Override public int getMenuHeight() { return 0;
	}
	@Override public int getMenuWidth() { return 0;
	}
	@Override public boolean isResized() { return false;
	}
	@Override public int getRevision() { return 0;
	}
	@Override public int[] getVarps() { return null;
	}
	@Override public int[] getServerVarps() { return null;
	}
	@Override public long[] getVarpsLong() { return null;
	}
	@Override public long[] getServerVarpsLong() { return null;
	}
	@Override public java.util.Map<java.lang.Integer, java.lang.Object> getVarcMap() { return null;
	}
	@Override public int getVarbitValue(int p0) { return rt4.VarpDomain.getVarbit(p0);
	}
	@Override public int getServerVarbitValue(int p0) { return rt4.VarpDomain.getVarbit(p0);
	}
	@Override public int getVarpValue(int p0) { return 0;
	}
	@Override public int getServerVarpValue(int p0) { return 0;
	}
	@Override public void setVarpValue(int p0, int p1) {
	}
	@Override public long getVarpLongValue(int p0) { return 0;
	}
	@Override public long getServerVarpLongValue(int p0) { return 0;
	}
	@Override public void setVarpLongValue(int p0, long p1) {
	}
	@Override public int getVarcIntValue(int p0) { return 0;
	}
	@Override public java.lang.String getVarcStrValue(int p0) { return null;
	}
	@Override public void setVarcStrValue(int p0, java.lang.String p1) {
	}
	@Override public void setVarcIntValue(int p0, int p1) {
	}
	@Override public void setVarbit(int p0, int p1) {
	}
	@Override public net.runelite.api.VarbitComposition getVarbit(int p0) { return null;
	}
	@Override public int getVarbitValue(int[] p0, int p1) { return 0;
	}
	@Override public void setVarbitValue(int[] p0, int p1, int p2) {
	}
	@Override public void queueChangedVarp(int p0) {
	}
	@Override public net.runelite.api.WidgetNode openInterface(int p0, int p1, int p2) { return null;
	}
	@Override public void closeInterface(net.runelite.api.WidgetNode p0, boolean p1) {
	}
	@Override public net.runelite.api.HashTable<net.runelite.api.widgets.WidgetConfigNode> getWidgetFlags() { return null;
	}
	@Override public net.runelite.api.widgets.WidgetConfigNode getWidgetConfig(net.runelite.api.widgets.Widget p0) { return null;
	}
	@Override public net.runelite.api.HashTable<net.runelite.api.WidgetNode> getComponentTable() { return null;
	}
	@Override public net.runelite.api.GrandExchangeOffer[] getGrandExchangeOffers() { return null;
	}
	@Override public boolean isPrayerActive(net.runelite.api.Prayer p0) { return false;
	}
	@Override public int getSkillExperience(net.runelite.api.Skill p0) { return 0;
	}
	@Override public long getOverallExperience() { return 0;
	}
	@Override public void refreshChat() {
	}
	@Override public java.util.Map<java.lang.Integer, net.runelite.api.ChatLineBuffer> getChatLineMap() { return null;
	}
	@Override public net.runelite.api.IterableHashTable<net.runelite.api.MessageNode> getMessages() { return null;
	}
	@Override public net.runelite.api.ObjectComposition getObjectDefinition(int p0) { return null;
	}
	@Override public net.runelite.api.NPCComposition getNpcDefinition(int p0) { return null;
	}
	@Override public net.runelite.api.StructComposition getStructComposition(int p0) { return null;
	}
	@Override public net.runelite.api.NodeCache getStructCompositionCache() { return null;
	}
	@Override public java.lang.Object[] getDBTableField(int p0, int p1, int p2) { return null;
	}
	@Override public net.runelite.api.dbtable.DBRowConfig getDBRowConfig(int p0) { return null;
	}
	@Override public java.util.List<java.lang.Integer> getDBRowsByValue(int p0, int p1, int p2, java.lang.Object p3) { return null;
	}
	@Override public java.util.List<java.lang.Integer> getDBTableRows(int p0) { return null;
	}
	@Override public net.runelite.api.worldmap.MapElementConfig getMapElementConfig(int p0) { return null;
	}
	@Override public net.runelite.api.IndexedSprite[] getMapScene() { return null;
	}
	@Override public net.runelite.api.SpritePixels[] getMapDots() { return null;
	}
	@Override public int getGameCycle() { return 0;
	}
	@Override public net.runelite.api.SpritePixels[] getMapIcons() { return null;
	}
	@Override public net.runelite.api.IndexedSprite[] getModIcons() { return null;
	}
	@Override public void setModIcons(net.runelite.api.IndexedSprite[] p0) {
	}
	@Override public net.runelite.api.IndexedSprite createIndexedSprite() { return null;
	}
	@Override public net.runelite.api.SpritePixels createSpritePixels(int[] p0, int p1, int p2) { return null;
	}
	@Override public net.runelite.api.coords.LocalPoint getLocalDestinationLocation() { return null;
	}
	@Override public net.runelite.api.RuneLiteObject createRuneLiteObject() { return null;
	}
	@Override public void registerRuneLiteObject(net.runelite.api.RuneLiteObjectController p0) {
	}
	@Override public void removeRuneLiteObject(net.runelite.api.RuneLiteObjectController p0) {
	}
	@Override public boolean isRuneLiteObjectRegistered(net.runelite.api.RuneLiteObjectController p0) { return false;
	}
	@Override public net.runelite.api.ModelData loadModelData(int p0) { return null;
	}
	@Override public net.runelite.api.ModelData mergeModels(net.runelite.api.ModelData[] p0, int p1) { return null;
	}
	@Override public net.runelite.api.ModelData mergeModels(net.runelite.api.ModelData... p0) { return null;
	}
	@Override public net.runelite.api.Model loadModel(int p0) { return null;
	}
	@Override public net.runelite.api.Model loadModel(int p0, short[] p1, short[] p2) { return null;
	}
	@Override public net.runelite.api.Animation loadAnimation(int p0) { return null;
	}
	@Override public int getMusicVolume() { return 0;
	}
	@Override public void setMusicVolume(int p0) {
	}
	@Override public void playSoundEffect(int p0) {
	}
	@Override public void playSoundEffect(int p0, int p1, int p2, int p3) {
	}
	@Override public void playSoundEffect(int p0, int p1, int p2, int p3, int p4) {
	}
	@Override public void playSoundEffect(int p0, int p1) {
	}
	@Override public net.runelite.api.AmbientSoundComposition getAmbientSound() { return null;
	}
	@Override public void setAmbientSound(net.runelite.api.AmbientSoundComposition p0) {
	}
	@Override public java.util.List<net.runelite.api.MidiRequest> getActiveMidiRequests() { return null;
	}
	@Override public net.runelite.api.BufferProvider getBufferProvider() { return null;
	}
	@Override public int getMouseIdleTicks() { return 0;
	}
	@Override public long getMouseLastPressedMillis() { return 0;
	}
	@Override public int getKeyboardIdleTicks() { return 0;
	}
	@Override public void changeMemoryMode(boolean p0) {
	}
	@Override public net.runelite.api.ItemContainer getItemContainer(net.runelite.api.InventoryID p0) { return null;
	}
	@Override public net.runelite.api.ItemContainer getItemContainer(int p0) { return null;
	}
	@Override public net.runelite.api.HashTable<net.runelite.api.ItemContainer> getItemContainers() { return null;
	}
	@Override public int getIntStackSize() { return 0;
	}
	@Override public void setIntStackSize(int p0) {
	}
	@Override public int[] getIntStack() { return null;
	}
	@Override public int getObjectStackSize() { return 0;
	}
	@Override public void setObjectStackSize(int p0) {
	}
	@Override public java.lang.Object[] getObjectStack() { return null;
	}
	@Override public int getArraySizes(int p0) { return 0;
	}
	@Override public int[] getArray(int p0) { return null;
	}
	@Override public net.runelite.api.widgets.Widget getScriptActiveWidget() { return null;
	}
	@Override public net.runelite.api.widgets.Widget getScriptDotWidget() { return null;
	}
	@Override public boolean isFriended(java.lang.String p0, boolean p1) { return false;
	}
	@Override public net.runelite.api.FriendsChatManager getFriendsChatManager() { return null;
	}
	@Override public net.runelite.api.FriendContainer getFriendContainer() { return null;
	}
	@Override public net.runelite.api.NameableContainer<net.runelite.api.Ignore> getIgnoreContainer() { return null;
	}
	@Override public net.runelite.api.Preferences getPreferences() { return null;
	}
	@Override public int getCameraYawTarget() { return 0;
	}
	@Override public int getCameraPitchTarget() { return 0;
	}
	@Override public void setCameraYawTarget(int p0) {
	}
	@Override public void setCameraPitchTarget(int p0) {
	}
	@Override public void setCameraSpeed(float p0) {
	}
	@Override public void setCameraMouseButtonMask(int p0) {
	}
	@Override public void setCameraPitchRelaxerEnabled(boolean p0) {
	}
	@Override public void setInvertYaw(boolean p0) {
	}
	@Override public void setInvertPitch(boolean p0) {
	}
	@Override public net.runelite.api.RenderOverview getRenderOverview() { return null;
	}
	@Override public net.runelite.api.worldmap.WorldMap getWorldMap() { return null;
	}
	@Override public boolean isStretchedEnabled() { return false;
	}
	@Override public void setStretchedEnabled(boolean p0) {
	}
	@Override public boolean isStretchedFast() { return false;
	}
	@Override public void setStretchedFast(boolean p0) {
	}
	@Override public void setStretchedIntegerScaling(boolean p0) {
	}
	@Override public void setStretchedKeepAspectRatio(boolean p0) {
	}
	@Override public void setScalingFactor(int p0) {
	}
	@Override public void invalidateStretching(boolean p0) {
	}
	@Override public java.awt.Dimension getStretchedDimensions() { return null;
	}
	@Override public void changeWorld(net.runelite.api.World p0) {
	}
	@Override public net.runelite.api.World createWorld() { return null;
	}
	@Override public net.runelite.api.SpritePixels drawInstanceMap(int p0) { return null;
	}
	@Override public void runScript(java.lang.Object... p0) {
	}
	@Override public net.runelite.api.ScriptEventBuilder createScriptEventBuilder(java.lang.Object... p0) { return null;
	}
	@Override public boolean hasHintArrow() { return false;
	}
	@Override public int getHintArrowType() { return 0;
	}
	@Override public void clearHintArrow() {
	}
	@Override public void setHintArrow(net.runelite.api.coords.WorldPoint p0) {
	}
	@Override public void setHintArrow(net.runelite.api.coords.LocalPoint p0) {
	}
	@Override public void setHintArrow(net.runelite.api.Player p0) {
	}
	@Override public void setHintArrow(net.runelite.api.NPC p0) {
	}
	@Override public net.runelite.api.coords.WorldPoint getHintArrowPoint() { return null;
	}
	@Override public net.runelite.api.Player getHintArrowPlayer() { return null;
	}
	@Override public net.runelite.api.NPC getHintArrowNpc() { return null;
	}
	@Override public java.util.function.IntPredicate getAnimationInterpolationFilter() { return null;
	}
	@Override public void setAnimationInterpolationFilter(java.util.function.IntPredicate p0) {
	}
	@Override public int[] getBoostedSkillLevels() { return null;
	}
	@Override public int[] getRealSkillLevels() { return null;
	}
	@Override public int[] getSkillExperiences() { return null;
	}
	@Override public void queueChangedSkill(net.runelite.api.Skill p0) {
	}
	@Override public java.util.Map<java.lang.Integer, net.runelite.api.SpritePixels> getSpriteOverrides() { return null;
	}
	@Override public java.util.Map<java.lang.Integer, net.runelite.api.SpritePixels> getWidgetSpriteOverrides() { return null;
	}
	@Override public void setCompass(net.runelite.api.SpritePixels p0) {
	}
	@Override public net.runelite.api.NodeCache getWidgetSpriteCache() { return null;
	}
	@Override public int getTickCount() { return 0;
	}
	@Override public void setTickCount(int p0) {
	}
	@Override public void setInventoryDragDelay(int p0) {
	}
	@Override public java.lang.String getWorldHost() { return null;
	}
	@Override public java.util.EnumSet<net.runelite.api.WorldType> getWorldType() { return null;
	}
	@Override public int getCameraMode() { return 0;
	}
	@Override public void setCameraMode(int p0) {
	}
	@Override public float getCameraFocalPointX() { return 0;
	}
	@Override public void setCameraFocalPointX(float p0) {
	}
	@Override public float getCameraFocalPointY() { return 0;
	}
	@Override public void setCameraFocalPointY(float p0) {
	}
	@Override public float getCameraFocalPointZ() { return 0;
	}
	@Override public void setCameraFocalPointZ(float p0) {
	}
	@Override public void setFreeCameraSpeed(int p0) {
	}
	@Override public int getOculusOrbState() { return 0;
	}
	@Override public void setOculusOrbState(int p0) {
	}
	@Override public void setOculusOrbNormalSpeed(int p0) {
	}
	@Override public int getOculusOrbFocalPointX() { return 0;
	}
	@Override public int getOculusOrbFocalPointY() { return 0;
	}
	@Override public void openWorldHopper() {
	}
	@Override public void hopToWorld(net.runelite.api.World p0) {
	}
	@Override public void setSkyboxColor(int p0) {
	}
	@Override public int getSkyboxColor() { return 0;
	}
	@Override public boolean isGpu() { return false;
	}
	@Override public void setGpuFlags(int p0) {
	}
	@Override public void setExpandedMapLoading(int p0) {
	}
	@Override public int getExpandedMapLoading() { return 0;
	}
	@Override public int get3dZoom() { return 0;
	}
	@Override public int getCenterX() { return 0;
	}
	@Override public int getCenterY() { return 0;
	}
	@Override public net.runelite.api.TextureProvider getTextureProvider() { return null;
	}
	@Override public int getRasterizer3D_clipMidX2() { return 0;
	}
	@Override public int getRasterizer3D_clipNegativeMidX() { return 0;
	}
	@Override public int getRasterizer3D_clipNegativeMidY() { return 0;
	}
	@Override public int getRasterizer3D_clipMidY2() { return 0;
	}
	@Override public void checkClickbox(net.runelite.api.Projection p0, net.runelite.api.Model p1, int p2, int p3, int p4, int p5, long p6) {
	}
	@Override public boolean isWidgetSelected() { return false;
	}
	@Override public void setWidgetSelected(boolean p0) {
	}
	@Override public net.runelite.api.widgets.Widget getSelectedWidget() { return null;
	}
	@Override public net.runelite.api.widgets.Widget getFocusedInputFieldWidget() { return null;
	}
	@Override public net.runelite.api.NodeCache getItemCompositionCache() { return null;
	}
	@Override public net.runelite.api.NodeCache getObjectCompositionCache() { return null;
	}
	@Override public net.runelite.api.NodeCache getAnimationCache() { return null;
	}
	@Override public net.runelite.api.SpritePixels[] getCrossSprites() { return null;
	}
	@Override public net.runelite.api.EnumComposition getEnum(int p0) { return null;
	}
	@Override public void draw2010Menu(int p0) {
	}
	@Override public void drawOriginalMenu(int p0) {
	}
	@Override public void resetHealthBarCaches() {
	}
	@Override public int getItemCount() { return 0;
	}
	@Override public void setAllWidgetsAreOpTargetable(boolean p0) {
	}
	@Override public void setGeSearchResultCount(int p0) {
	}
	@Override public void setGeSearchResultIds(short[] p0) {
	}
	@Override public void setGeSearchResultIndex(int p0) {
	}
	@Override public void setLoginScreen(net.runelite.api.SpritePixels p0) {
	}
	@Override public void setShouldRenderLoginScreenFire(boolean p0) {
	}
	@Override public boolean isKeyPressed(int p0) { return false;
	}
	@Override public long[] getCrossWorldMessageIds() { return null;
	}
	@Override public int getCrossWorldMessageIdsIndex() { return 0;
	}
	@Override public net.runelite.api.clan.ClanChannel getClanChannel() { return null;
	}
	@Override public net.runelite.api.clan.ClanChannel getGuestClanChannel() { return null;
	}
	@Override public net.runelite.api.clan.ClanSettings getClanSettings() { return null;
	}
	@Override public net.runelite.api.clan.ClanSettings getGuestClanSettings() { return null;
	}
	@Override public net.runelite.api.clan.ClanChannel getClanChannel(int p0) { return null;
	}
	@Override public net.runelite.api.clan.ClanSettings getClanSettings(int p0) { return null;
	}
	@Override public void setUnlockedFps(boolean p0) {
	}
	@Override public void setUnlockedFpsTarget(int p0) {
	}
	@Override public net.runelite.api.Deque<net.runelite.api.AmbientSoundEffect> getAmbientSoundEffects() { return null;
	}
	@Override public void setIdleTimeout(int p0) {
	}
	@Override public int getIdleTimeout() { return 0;
	}
	@Override public boolean isMinimapZoom() { return false;
	}
	@Override public void setMinimapZoom(boolean p0) {
	}
	@Override public double getMinimapZoom() { return 0;
	}
	@Override public void setMinimapZoom(double p0) {
	}
	@Override public void setMinimapTileDrawer(net.runelite.api.TileFunction p0) {
	}
	@Override public net.runelite.api.Rasterizer getRasterizer() { return null;
	}
	@Override public void menuAction(int p0, int p1, net.runelite.api.MenuAction p2, int p3, int p4, java.lang.String p5, java.lang.String p6) {
	}
	@Override public net.runelite.api.WorldView getWorldView(int p0) { return null;
	}
	@Override public net.runelite.api.WorldView getTopLevelWorldView() { return null;
	}
	@Override public boolean isCameraShakeDisabled() { return false;
	}
	@Override public void setCameraShakeDisabled(boolean p0) {
	}
	@Override public int getDraw2DMask() { return 0;
	}
	@Override public void setDraw2DMask(int p0) {
	}
	@Override public int[][][] getInstanceTemplateChunks() { return null;
	}
	@Override public boolean isInInstancedRegion() { return false;
	}
	@Override public int[] getMapRegions() { return null;
	}
	@Override public net.runelite.api.Projectile createProjectile(int p0, int p1, int p2, int p3, int p4, int p5, int p6, int p7, int p8, int p9, net.runelite.api.Actor p10, int p11, int p12) { return null;
	}
	@Override public net.runelite.api.Projectile createProjectile(int p0, net.runelite.api.coords.WorldPoint p1, int p2, net.runelite.api.Actor p3, net.runelite.api.coords.WorldPoint p4, int p5, net.runelite.api.Actor p6, int p7, int p8, int p9, int p10) { return null;
	}
	@Override public net.runelite.api.Deque<net.runelite.api.Projectile> getProjectiles() { return null;
	}
	@Override public net.runelite.api.Model applyTransformations(net.runelite.api.Model p0, net.runelite.api.Animation p1, int p2, net.runelite.api.Animation p3, int p4) { return null;
	}
	@Override public net.runelite.api.SceneTilePaint createSceneTilePaint(int p0, int p1, int p2, int p3, int p4, int p5, boolean p6) { return null;
	}
	@Override public net.runelite.api.CameraFocusableEntity getCameraFocusEntity() { return null;
	}
	@Override public net.runelite.api.WorldView findWorldViewFromWorldPoint(net.runelite.api.coords.WorldPoint p0) { return null;
	}
	@Override public java.io.FileDescriptor getSocketFD() { return null;
	}
	@Override public java.lang.String macroExpand(java.lang.String p0) { return null;
	}
	@Override public void switchJagexAccount(java.lang.String p0, java.lang.String p1, java.lang.String p2) {
	}
}
