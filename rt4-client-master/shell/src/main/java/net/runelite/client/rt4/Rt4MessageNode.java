/*
 * 9Lite chat message adapter (not RuneLite code).
 */
package net.runelite.client.rt4;

import net.runelite.api.ChatMessageType;
import net.runelite.api.MessageNode;
import net.runelite.api.Node;

/**
 * A chat message built from RT4's chat history arrays. RT4 keeps the last 100
 * messages in parallel arrays rather than in message nodes, so the bridge
 * copies one message into this.
 */
public final class Rt4MessageNode implements MessageNode {
	private final ChatMessageType type;
	private String name;
	private String sender;
	private String value;
	private int timestamp;
	private String runeLiteFormatMessage;

	public Rt4MessageNode(ChatMessageType type, String name, String sender, String value, int timestamp) {
		this.type = type;
		this.name = name == null ? "" : name;
		this.sender = sender == null ? "" : sender;
		this.value = value == null ? "" : value;
		this.timestamp = timestamp;
	}

	@Override
	public int getId() {
		return 0;
	}

	@Override
	public ChatMessageType getType() {
		return type;
	}

	@Override
	public String getName() {
		return name;
	}

	@Override
	public void setName(String name) {
		this.name = name;
	}

	@Override
	public String getSender() {
		return sender;
	}

	@Override
	public void setSender(String sender) {
		this.sender = sender;
	}

	@Override
	public String getValue() {
		return value;
	}

	@Override
	public void setValue(String value) {
		this.value = value;
	}

	@Override
	public String getRuneLiteFormatMessage() {
		return runeLiteFormatMessage;
	}

	@Override
	public void setRuneLiteFormatMessage(String runeLiteFormatMessage) {
		this.runeLiteFormatMessage = runeLiteFormatMessage;
	}

	@Override
	public int getTimestamp() {
		return timestamp;
	}

	@Override
	public void setTimestamp(int timestamp) {
		this.timestamp = timestamp;
	}

	@Override
	public Node getNext() {
		return null;
	}

	@Override
	public Node getPrevious() {
		return null;
	}

	@Override
	public long getHash() {
		return 0L;
	}
}
