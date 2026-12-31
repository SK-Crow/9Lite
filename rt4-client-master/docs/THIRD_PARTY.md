# Third-party code and assets

9Lite vendors parts of RuneLite. RuneLite is licensed under the
BSD 2-Clause License; every copied file keeps its original copyright header and
the license text below. Files are copied from `runelite-master/` without
modification unless a note says otherwise.

## RuneLite license

```
BSD 2-Clause License

Copyright (c) 2016-2017, Adam <Adam@sigterm.info>
All rights reserved.

Redistribution and use in source and binary forms, with or without
modification, are permitted provided that the following conditions are met:

* Redistributions of source code must retain the above copyright notice, this
  list of conditions and the following disclaimer.

* Redistributions in binary form must reproduce the above copyright notice,
  this list of conditions and the following disclaimer in the documentation
  and/or other materials provided with the distribution.

THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE
FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL
DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR
SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER
CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY,
OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE
OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
```

## Copied from RuneLite

384 files, sourced from `runelite-master/runelite-api/src/main/java` and
`runelite-master/runelite-client/src/main/java`.

### runelite-api and Jagex OAuth API (299 files)

* `shell/src/main/java/com/jagex/oldscape/pub/OAuthApi.java`
* `shell/src/main/java/net/runelite/api/AABB.java`
* `shell/src/main/java/net/runelite/api/Actor.java`
* `shell/src/main/java/net/runelite/api/ActorSpotAnim.java`
* `shell/src/main/java/net/runelite/api/AmbientSoundComposition.java`
* `shell/src/main/java/net/runelite/api/AmbientSoundEffect.java`
* `shell/src/main/java/net/runelite/api/Animation.java`
* `shell/src/main/java/net/runelite/api/AnimationController.java`
* `shell/src/main/java/net/runelite/api/AnimationID.java`
* `shell/src/main/java/net/runelite/api/BufferProvider.java`
* `shell/src/main/java/net/runelite/api/CameraFocusableEntity.java`
* `shell/src/main/java/net/runelite/api/ChatLineBuffer.java`
* `shell/src/main/java/net/runelite/api/ChatMessageType.java`
* `shell/src/main/java/net/runelite/api/ChatPlayer.java`
* `shell/src/main/java/net/runelite/api/Client.java`
* `shell/src/main/java/net/runelite/api/ClientConfiguration.java`
* `shell/src/main/java/net/runelite/api/CollisionData.java`
* `shell/src/main/java/net/runelite/api/CollisionDataFlag.java`
* `shell/src/main/java/net/runelite/api/ColorTextureOverride.java`
* `shell/src/main/java/net/runelite/api/Constants.java`
* `shell/src/main/java/net/runelite/api/DecorativeObject.java`
* `shell/src/main/java/net/runelite/api/Deque.java`
* `shell/src/main/java/net/runelite/api/DynamicObject.java`
* `shell/src/main/java/net/runelite/api/EntityOps.java`
* `shell/src/main/java/net/runelite/api/EnumComposition.java`
* `shell/src/main/java/net/runelite/api/EnumID.java`
* `shell/src/main/java/net/runelite/api/EquipmentInventorySlot.java`
* `shell/src/main/java/net/runelite/api/Experience.java`
* `shell/src/main/java/net/runelite/api/FloatProjection.java`
* `shell/src/main/java/net/runelite/api/FontID.java`
* `shell/src/main/java/net/runelite/api/FontTypeFace.java`
* `shell/src/main/java/net/runelite/api/Friend.java`
* `shell/src/main/java/net/runelite/api/FriendContainer.java`
* `shell/src/main/java/net/runelite/api/FriendsChatManager.java`
* `shell/src/main/java/net/runelite/api/FriendsChatMember.java`
* `shell/src/main/java/net/runelite/api/FriendsChatRank.java`
* `shell/src/main/java/net/runelite/api/GameEngine.java`
* `shell/src/main/java/net/runelite/api/GameObject.java`
* `shell/src/main/java/net/runelite/api/GameState.java`
* `shell/src/main/java/net/runelite/api/GrandExchangeOffer.java`
* `shell/src/main/java/net/runelite/api/GrandExchangeOfferState.java`
* `shell/src/main/java/net/runelite/api/GraphicID.java`
* `shell/src/main/java/net/runelite/api/GraphicsObject.java`
* `shell/src/main/java/net/runelite/api/GroundObject.java`
* `shell/src/main/java/net/runelite/api/HashTable.java`
* `shell/src/main/java/net/runelite/api/HeadIcon.java`
* `shell/src/main/java/net/runelite/api/HealthBarConfig.java`
* `shell/src/main/java/net/runelite/api/HintArrowType.java`
* `shell/src/main/java/net/runelite/api/Hitsplat.java`
* `shell/src/main/java/net/runelite/api/HitsplatID.java`
* `shell/src/main/java/net/runelite/api/IconID.java`
* `shell/src/main/java/net/runelite/api/Ignore.java`
* `shell/src/main/java/net/runelite/api/IndexDataBase.java`
* `shell/src/main/java/net/runelite/api/IndexedObjectSet.java`
* `shell/src/main/java/net/runelite/api/IndexedSprite.java`
* `shell/src/main/java/net/runelite/api/InstanceTemplates.java`
* `shell/src/main/java/net/runelite/api/IntProjection.java`
* `shell/src/main/java/net/runelite/api/IntegerNode.java`
* `shell/src/main/java/net/runelite/api/InventoryID.java`
* `shell/src/main/java/net/runelite/api/Item.java`
* `shell/src/main/java/net/runelite/api/ItemComposition.java`
* `shell/src/main/java/net/runelite/api/ItemContainer.java`
* `shell/src/main/java/net/runelite/api/ItemID.java`
* `shell/src/main/java/net/runelite/api/ItemLayer.java`
* `shell/src/main/java/net/runelite/api/IterableHashTable.java`
* `shell/src/main/java/net/runelite/api/JagexColor.java`
* `shell/src/main/java/net/runelite/api/KeyCode.java`
* `shell/src/main/java/net/runelite/api/MainBufferProvider.java`
* `shell/src/main/java/net/runelite/api/Menu.java`
* `shell/src/main/java/net/runelite/api/MenuAction.java`
* `shell/src/main/java/net/runelite/api/MenuEntry.java`
* `shell/src/main/java/net/runelite/api/Mesh.java`
* `shell/src/main/java/net/runelite/api/MessageNode.java`
* `shell/src/main/java/net/runelite/api/MidiRequest.java`
* `shell/src/main/java/net/runelite/api/Model.java`
* `shell/src/main/java/net/runelite/api/ModelData.java`
* `shell/src/main/java/net/runelite/api/NPC.java`
* `shell/src/main/java/net/runelite/api/NPCComposition.java`
* `shell/src/main/java/net/runelite/api/Nameable.java`
* `shell/src/main/java/net/runelite/api/NameableContainer.java`
* `shell/src/main/java/net/runelite/api/Node.java`
* `shell/src/main/java/net/runelite/api/NodeCache.java`
* `shell/src/main/java/net/runelite/api/NpcID.java`
* `shell/src/main/java/net/runelite/api/NpcOverrides.java`
* `shell/src/main/java/net/runelite/api/NullItemID.java`
* `shell/src/main/java/net/runelite/api/NullNpcID.java`
* `shell/src/main/java/net/runelite/api/NullObjectID.java`
* `shell/src/main/java/net/runelite/api/ObjectComposition.java`
* `shell/src/main/java/net/runelite/api/ObjectID.java`
* `shell/src/main/java/net/runelite/api/PacketBuffer.java`
* `shell/src/main/java/net/runelite/api/ParamHolder.java`
* `shell/src/main/java/net/runelite/api/ParamID.java`
* `shell/src/main/java/net/runelite/api/PendingLogin.java`
* `shell/src/main/java/net/runelite/api/Perspective.java`
* `shell/src/main/java/net/runelite/api/Player.java`
* `shell/src/main/java/net/runelite/api/PlayerComposition.java`
* `shell/src/main/java/net/runelite/api/Point.java`
* `shell/src/main/java/net/runelite/api/Prayer.java`
* `shell/src/main/java/net/runelite/api/Preferences.java`
* `shell/src/main/java/net/runelite/api/Projectile.java`
* `shell/src/main/java/net/runelite/api/Projection.java`
* `shell/src/main/java/net/runelite/api/Quest.java`
* `shell/src/main/java/net/runelite/api/QuestState.java`
* `shell/src/main/java/net/runelite/api/RandomSound.java`
* `shell/src/main/java/net/runelite/api/Rasterizer.java`
* `shell/src/main/java/net/runelite/api/RenderOverview.java`
* `shell/src/main/java/net/runelite/api/Renderable.java`
* `shell/src/main/java/net/runelite/api/RuneLiteObject.java`
* `shell/src/main/java/net/runelite/api/RuneLiteObjectController.java`
* `shell/src/main/java/net/runelite/api/Scene.java`
* `shell/src/main/java/net/runelite/api/SceneTileModel.java`
* `shell/src/main/java/net/runelite/api/SceneTilePaint.java`
* `shell/src/main/java/net/runelite/api/Script.java`
* `shell/src/main/java/net/runelite/api/ScriptArguments.java`
* `shell/src/main/java/net/runelite/api/ScriptEvent.java`
* `shell/src/main/java/net/runelite/api/ScriptEventBuilder.java`
* `shell/src/main/java/net/runelite/api/ScriptID.java`
* `shell/src/main/java/net/runelite/api/SettingID.java`
* `shell/src/main/java/net/runelite/api/Skill.java`
* `shell/src/main/java/net/runelite/api/SkullIcon.java`
* `shell/src/main/java/net/runelite/api/SoundEffectID.java`
* `shell/src/main/java/net/runelite/api/SoundEffectVolume.java`
* `shell/src/main/java/net/runelite/api/SpriteID.java`
* `shell/src/main/java/net/runelite/api/SpritePixels.java`
* `shell/src/main/java/net/runelite/api/StructComposition.java`
* `shell/src/main/java/net/runelite/api/StructID.java`
* `shell/src/main/java/net/runelite/api/Texture.java`
* `shell/src/main/java/net/runelite/api/TextureProvider.java`
* `shell/src/main/java/net/runelite/api/Tile.java`
* `shell/src/main/java/net/runelite/api/TileFunction.java`
* `shell/src/main/java/net/runelite/api/TileItem.java`
* `shell/src/main/java/net/runelite/api/TileObject.java`
* `shell/src/main/java/net/runelite/api/VarClientInt.java`
* `shell/src/main/java/net/runelite/api/VarClientStr.java`
* `shell/src/main/java/net/runelite/api/VarPlayer.java`
* `shell/src/main/java/net/runelite/api/VarbitComposition.java`
* `shell/src/main/java/net/runelite/api/Varbits.java`
* `shell/src/main/java/net/runelite/api/WallObject.java`
* `shell/src/main/java/net/runelite/api/WidgetNode.java`
* `shell/src/main/java/net/runelite/api/World.java`
* `shell/src/main/java/net/runelite/api/WorldEntity.java`
* `shell/src/main/java/net/runelite/api/WorldEntityConfig.java`
* `shell/src/main/java/net/runelite/api/WorldMapData.java`
* `shell/src/main/java/net/runelite/api/WorldType.java`
* `shell/src/main/java/net/runelite/api/WorldView.java`
* `shell/src/main/java/net/runelite/api/annotations/Component.java`
* `shell/src/main/java/net/runelite/api/annotations/HitsplatType.java`
* `shell/src/main/java/net/runelite/api/annotations/Interface.java`
* `shell/src/main/java/net/runelite/api/annotations/VarCInt.java`
* `shell/src/main/java/net/runelite/api/annotations/VarCStr.java`
* `shell/src/main/java/net/runelite/api/annotations/Varbit.java`
* `shell/src/main/java/net/runelite/api/annotations/Varp.java`
* `shell/src/main/java/net/runelite/api/annotations/VisibleForDevtools.java`
* `shell/src/main/java/net/runelite/api/annotations/VisibleForExternalPlugins.java`
* `shell/src/main/java/net/runelite/api/clan/ClanChannel.java`
* `shell/src/main/java/net/runelite/api/clan/ClanChannelMember.java`
* `shell/src/main/java/net/runelite/api/clan/ClanID.java`
* `shell/src/main/java/net/runelite/api/clan/ClanMember.java`
* `shell/src/main/java/net/runelite/api/clan/ClanRank.java`
* `shell/src/main/java/net/runelite/api/clan/ClanSettings.java`
* `shell/src/main/java/net/runelite/api/clan/ClanTitle.java`
* `shell/src/main/java/net/runelite/api/coords/Angle.java`
* `shell/src/main/java/net/runelite/api/coords/Direction.java`
* `shell/src/main/java/net/runelite/api/coords/LocalPoint.java`
* `shell/src/main/java/net/runelite/api/coords/WorldArea.java`
* `shell/src/main/java/net/runelite/api/coords/WorldPoint.java`
* `shell/src/main/java/net/runelite/api/dbtable/DBRowConfig.java`
* `shell/src/main/java/net/runelite/api/events/AccountHashChanged.java`
* `shell/src/main/java/net/runelite/api/events/ActorDeath.java`
* `shell/src/main/java/net/runelite/api/events/AmbientSoundChanged.java`
* `shell/src/main/java/net/runelite/api/events/AmbientSoundEffectCreated.java`
* `shell/src/main/java/net/runelite/api/events/AnimationChanged.java`
* `shell/src/main/java/net/runelite/api/events/AreaSoundEffectPlayed.java`
* `shell/src/main/java/net/runelite/api/events/BeforeMenuRender.java`
* `shell/src/main/java/net/runelite/api/events/BeforeRender.java`
* `shell/src/main/java/net/runelite/api/events/CanvasSizeChanged.java`
* `shell/src/main/java/net/runelite/api/events/ChatMessage.java`
* `shell/src/main/java/net/runelite/api/events/ClanChannelChanged.java`
* `shell/src/main/java/net/runelite/api/events/ClanMemberJoined.java`
* `shell/src/main/java/net/runelite/api/events/ClanMemberLeft.java`
* `shell/src/main/java/net/runelite/api/events/ClientTick.java`
* `shell/src/main/java/net/runelite/api/events/CommandExecuted.java`
* `shell/src/main/java/net/runelite/api/events/DecorativeObjectDespawned.java`
* `shell/src/main/java/net/runelite/api/events/DecorativeObjectSpawned.java`
* `shell/src/main/java/net/runelite/api/events/FakeXpDrop.java`
* `shell/src/main/java/net/runelite/api/events/FocusChanged.java`
* `shell/src/main/java/net/runelite/api/events/FriendsChatMemberJoined.java`
* `shell/src/main/java/net/runelite/api/events/FriendsChatMemberLeft.java`
* `shell/src/main/java/net/runelite/api/events/FriendsChatSync.java`
* `shell/src/main/java/net/runelite/api/events/GameObjectDespawned.java`
* `shell/src/main/java/net/runelite/api/events/GameObjectSpawned.java`
* `shell/src/main/java/net/runelite/api/events/GameStateChanged.java`
* `shell/src/main/java/net/runelite/api/events/GameTick.java`
* `shell/src/main/java/net/runelite/api/events/GrandExchangeOfferChanged.java`
* `shell/src/main/java/net/runelite/api/events/GrandExchangeSearched.java`
* `shell/src/main/java/net/runelite/api/events/GraphicChanged.java`
* `shell/src/main/java/net/runelite/api/events/GraphicsObjectCreated.java`
* `shell/src/main/java/net/runelite/api/events/GroundObjectDespawned.java`
* `shell/src/main/java/net/runelite/api/events/GroundObjectSpawned.java`
* `shell/src/main/java/net/runelite/api/events/HitsplatApplied.java`
* `shell/src/main/java/net/runelite/api/events/InteractingChanged.java`
* `shell/src/main/java/net/runelite/api/events/ItemContainerChanged.java`
* `shell/src/main/java/net/runelite/api/events/ItemDespawned.java`
* `shell/src/main/java/net/runelite/api/events/ItemQuantityChanged.java`
* `shell/src/main/java/net/runelite/api/events/ItemSpawned.java`
* `shell/src/main/java/net/runelite/api/events/MenuEntryAdded.java`
* `shell/src/main/java/net/runelite/api/events/MenuOpened.java`
* `shell/src/main/java/net/runelite/api/events/MenuOptionClicked.java`
* `shell/src/main/java/net/runelite/api/events/MenuShouldLeftClick.java`
* `shell/src/main/java/net/runelite/api/events/NameableNameChanged.java`
* `shell/src/main/java/net/runelite/api/events/NpcChanged.java`
* `shell/src/main/java/net/runelite/api/events/NpcDespawned.java`
* `shell/src/main/java/net/runelite/api/events/NpcSpawned.java`
* `shell/src/main/java/net/runelite/api/events/OverheadTextChanged.java`
* `shell/src/main/java/net/runelite/api/events/PlayerChanged.java`
* `shell/src/main/java/net/runelite/api/events/PlayerDespawned.java`
* `shell/src/main/java/net/runelite/api/events/PlayerMenuOptionsChanged.java`
* `shell/src/main/java/net/runelite/api/events/PlayerSpawned.java`
* `shell/src/main/java/net/runelite/api/events/PostAnimation.java`
* `shell/src/main/java/net/runelite/api/events/PostClientTick.java`
* `shell/src/main/java/net/runelite/api/events/PostHealthBarConfig.java`
* `shell/src/main/java/net/runelite/api/events/PostItemComposition.java`
* `shell/src/main/java/net/runelite/api/events/PostMenuSort.java`
* `shell/src/main/java/net/runelite/api/events/PostObjectComposition.java`
* `shell/src/main/java/net/runelite/api/events/PostStructComposition.java`
* `shell/src/main/java/net/runelite/api/events/PreMapLoad.java`
* `shell/src/main/java/net/runelite/api/events/ProjectileMoved.java`
* `shell/src/main/java/net/runelite/api/events/RemovedFriend.java`
* `shell/src/main/java/net/runelite/api/events/ResizeableChanged.java`
* `shell/src/main/java/net/runelite/api/events/ScriptCallbackEvent.java`
* `shell/src/main/java/net/runelite/api/events/ScriptPostFired.java`
* `shell/src/main/java/net/runelite/api/events/ScriptPreFired.java`
* `shell/src/main/java/net/runelite/api/events/SoundEffectPlayed.java`
* `shell/src/main/java/net/runelite/api/events/StatChanged.java`
* `shell/src/main/java/net/runelite/api/events/UsernameChanged.java`
* `shell/src/main/java/net/runelite/api/events/VarClientIntChanged.java`
* `shell/src/main/java/net/runelite/api/events/VarClientStrChanged.java`
* `shell/src/main/java/net/runelite/api/events/VarbitChanged.java`
* `shell/src/main/java/net/runelite/api/events/VolumeChanged.java`
* `shell/src/main/java/net/runelite/api/events/WallObjectDespawned.java`
* `shell/src/main/java/net/runelite/api/events/WallObjectSpawned.java`
* `shell/src/main/java/net/runelite/api/events/WidgetClosed.java`
* `shell/src/main/java/net/runelite/api/events/WidgetDrag.java`
* `shell/src/main/java/net/runelite/api/events/WidgetLoaded.java`
* `shell/src/main/java/net/runelite/api/events/WorldChanged.java`
* `shell/src/main/java/net/runelite/api/events/WorldEntityDespawned.java`
* `shell/src/main/java/net/runelite/api/events/WorldEntitySpawned.java`
* `shell/src/main/java/net/runelite/api/events/WorldListLoad.java`
* `shell/src/main/java/net/runelite/api/events/WorldViewLoaded.java`
* `shell/src/main/java/net/runelite/api/events/WorldViewUnloaded.java`
* `shell/src/main/java/net/runelite/api/gameval/AmbientSoundID.java`
* `shell/src/main/java/net/runelite/api/gameval/AnimationID.java`
* `shell/src/main/java/net/runelite/api/gameval/DBTableID.java`
* `shell/src/main/java/net/runelite/api/gameval/InterfaceID.java`
* `shell/src/main/java/net/runelite/api/gameval/InventoryID.java`
* `shell/src/main/java/net/runelite/api/gameval/ItemID.java`
* `shell/src/main/java/net/runelite/api/gameval/NpcID.java`
* `shell/src/main/java/net/runelite/api/gameval/ObjectID.java`
* `shell/src/main/java/net/runelite/api/gameval/ObjectID1.java`
* `shell/src/main/java/net/runelite/api/gameval/SoundEffectID.java`
* `shell/src/main/java/net/runelite/api/gameval/SpotanimID.java`
* `shell/src/main/java/net/runelite/api/gameval/SpriteID.java`
* `shell/src/main/java/net/runelite/api/gameval/VarClientID.java`
* `shell/src/main/java/net/runelite/api/gameval/VarPlayerID.java`
* `shell/src/main/java/net/runelite/api/gameval/VarbitID.java`
* `shell/src/main/java/net/runelite/api/geometry/Geometry.java`
* `shell/src/main/java/net/runelite/api/geometry/RectangleUnion.java`
* `shell/src/main/java/net/runelite/api/geometry/Shapes.java`
* `shell/src/main/java/net/runelite/api/geometry/SimplePolygon.java`
* `shell/src/main/java/net/runelite/api/hooks/Callbacks.java`
* `shell/src/main/java/net/runelite/api/hooks/DrawCallbacks.java`
* `shell/src/main/java/net/runelite/api/kit/KitType.java`
* `shell/src/main/java/net/runelite/api/model/Jarvis.java`
* `shell/src/main/java/net/runelite/api/overlay/OverlayIndex.java`
* `shell/src/main/java/net/runelite/api/vars/AccountType.java`
* `shell/src/main/java/net/runelite/api/vars/InputType.java`
* `shell/src/main/java/net/runelite/api/widgets/ComponentID.java`
* `shell/src/main/java/net/runelite/api/widgets/InterfaceID.java`
* `shell/src/main/java/net/runelite/api/widgets/ItemQuantityMode.java`
* `shell/src/main/java/net/runelite/api/widgets/JavaScriptCallback.java`
* `shell/src/main/java/net/runelite/api/widgets/Widget.java`
* `shell/src/main/java/net/runelite/api/widgets/WidgetConfig.java`
* `shell/src/main/java/net/runelite/api/widgets/WidgetConfigNode.java`
* `shell/src/main/java/net/runelite/api/widgets/WidgetID.java`
* `shell/src/main/java/net/runelite/api/widgets/WidgetInfo.java`
* `shell/src/main/java/net/runelite/api/widgets/WidgetItem.java`
* `shell/src/main/java/net/runelite/api/widgets/WidgetModalMode.java`
* `shell/src/main/java/net/runelite/api/widgets/WidgetModelType.java`
* `shell/src/main/java/net/runelite/api/widgets/WidgetPositionMode.java`
* `shell/src/main/java/net/runelite/api/widgets/WidgetSizeMode.java`
* `shell/src/main/java/net/runelite/api/widgets/WidgetTextAlignment.java`
* `shell/src/main/java/net/runelite/api/widgets/WidgetType.java`
* `shell/src/main/java/net/runelite/api/widgets/WidgetUtil.java`
* `shell/src/main/java/net/runelite/api/worldmap/MapElementConfig.java`
* `shell/src/main/java/net/runelite/api/worldmap/WorldMap.java`
* `shell/src/main/java/net/runelite/api/worldmap/WorldMapData.java`
* `shell/src/main/java/net/runelite/api/worldmap/WorldMapIcon.java`
* `shell/src/main/java/net/runelite/api/worldmap/WorldMapRegion.java`
* `shell/src/main/java/net/runelite/api/worldmap/WorldMapRenderer.java`

### client UI classes (12 files)

* `shell/src/main/java/net/runelite/client/ui/Activatable.java`
* `shell/src/main/java/net/runelite/client/ui/ClientPanel.java`
* `shell/src/main/java/net/runelite/client/ui/ClientToolbar.java`
* `shell/src/main/java/net/runelite/client/ui/ClientToolbarPanel.java`
* `shell/src/main/java/net/runelite/client/ui/ClientUI.java`
* `shell/src/main/java/net/runelite/client/ui/ColorScheme.java`
* `shell/src/main/java/net/runelite/client/ui/ContainableFrame.java`
* `shell/src/main/java/net/runelite/client/ui/DynamicGridLayout.java`
* `shell/src/main/java/net/runelite/client/ui/MultiplexingPluginPanel.java`
* `shell/src/main/java/net/runelite/client/ui/NavigationButton.java`
* `shell/src/main/java/net/runelite/client/ui/PluginPanel.java`
* `shell/src/main/java/net/runelite/client/ui/UnitFormatterFactory.java`

### client UI look and feel (8 files)

* `shell/src/main/java/net/runelite/client/ui/laf/RuneLiteButtonUI.java`
* `shell/src/main/java/net/runelite/client/ui/laf/RuneLiteCheckBoxUI.java`
* `shell/src/main/java/net/runelite/client/ui/laf/RuneLiteLAF.java`
* `shell/src/main/java/net/runelite/client/ui/laf/RuneLiteRadioButtonUI.java`
* `shell/src/main/java/net/runelite/client/ui/laf/RuneLiteRootPaneUI.java`
* `shell/src/main/java/net/runelite/client/ui/laf/RuneLiteScrollBarUI.java`
* `shell/src/main/java/net/runelite/client/ui/laf/RuneLiteTabbedPaneUI.java`
* `shell/src/main/java/net/runelite/client/ui/laf/RuneLiteToggleButtonUI.java`

### client UI overlay components (1 files)

* `shell/src/main/java/net/runelite/client/ui/overlay/components/ComponentConstants.java`

### client utilities (11 files)

* `shell/src/main/java/net/runelite/client/util/ColorUtil.java`
* `shell/src/main/java/net/runelite/client/util/HotkeyListener.java`
* `shell/src/main/java/net/runelite/client/util/ImageUtil.java`
* `shell/src/main/java/net/runelite/client/util/JagexPrintableCharMatcher.java`
* `shell/src/main/java/net/runelite/client/util/LinkBrowser.java`
* `shell/src/main/java/net/runelite/client/util/OSType.java`
* `shell/src/main/java/net/runelite/client/util/ReflectUtil.java`
* `shell/src/main/java/net/runelite/client/util/RunnableExceptionLogger.java`
* `shell/src/main/java/net/runelite/client/util/SwingUtil.java`
* `shell/src/main/java/net/runelite/client/util/Text.java`
* `shell/src/main/java/net/runelite/client/util/WinUtil.java`

### client events (16 files)

* `shell/src/main/java/net/runelite/client/events/ChatInput.java`
* `shell/src/main/java/net/runelite/client/events/ChatboxInput.java`
* `shell/src/main/java/net/runelite/client/events/ClientShutdown.java`
* `shell/src/main/java/net/runelite/client/events/ConfigChanged.java`
* `shell/src/main/java/net/runelite/client/events/ConfigSync.java`
* `shell/src/main/java/net/runelite/client/events/ExternalPluginsChanged.java`
* `shell/src/main/java/net/runelite/client/events/NotificationFired.java`
* `shell/src/main/java/net/runelite/client/events/PartyChanged.java`
* `shell/src/main/java/net/runelite/client/events/PartyMemberAvatar.java`
* `shell/src/main/java/net/runelite/client/events/PluginMessage.java`
* `shell/src/main/java/net/runelite/client/events/PrivateMessageInput.java`
* `shell/src/main/java/net/runelite/client/events/ProfileChanged.java`
* `shell/src/main/java/net/runelite/client/events/RuneScapeProfileChanged.java`
* `shell/src/main/java/net/runelite/client/events/ScreenshotTaken.java`
* `shell/src/main/java/net/runelite/client/events/SessionClose.java`
* `shell/src/main/java/net/runelite/client/events/SessionOpen.java`

### client event bus (2 files)

* `shell/src/main/java/net/runelite/client/eventbus/EventBus.java`
* `shell/src/main/java/net/runelite/client/eventbus/Subscribe.java`

### client input (6 files)

* `shell/src/main/java/net/runelite/client/input/KeyListener.java`
* `shell/src/main/java/net/runelite/client/input/KeyManager.java`
* `shell/src/main/java/net/runelite/client/input/MouseAdapter.java`
* `shell/src/main/java/net/runelite/client/input/MouseListener.java`
* `shell/src/main/java/net/runelite/client/input/MouseManager.java`
* `shell/src/main/java/net/runelite/client/input/MouseWheelListener.java`

### client config types (29 files)

* `shell/src/main/java/net/runelite/client/config/Alpha.java`
* `shell/src/main/java/net/runelite/client/config/ChatColorConfig.java`
* `shell/src/main/java/net/runelite/client/config/Config.java`
* `shell/src/main/java/net/runelite/client/config/ConfigData.java`
* `shell/src/main/java/net/runelite/client/config/ConfigDescriptor.java`
* `shell/src/main/java/net/runelite/client/config/ConfigGroup.java`
* `shell/src/main/java/net/runelite/client/config/ConfigItem.java`
* `shell/src/main/java/net/runelite/client/config/ConfigItemDescriptor.java`
* `shell/src/main/java/net/runelite/client/config/ConfigObject.java`
* `shell/src/main/java/net/runelite/client/config/ConfigProfile.java`
* `shell/src/main/java/net/runelite/client/config/ConfigSection.java`
* `shell/src/main/java/net/runelite/client/config/ConfigSectionDescriptor.java`
* `shell/src/main/java/net/runelite/client/config/ConfigSerializer.java`
* `shell/src/main/java/net/runelite/client/config/ExpandResizeType.java`
* `shell/src/main/java/net/runelite/client/config/FlashNotification.java`
* `shell/src/main/java/net/runelite/client/config/FontType.java`
* `shell/src/main/java/net/runelite/client/config/Keybind.java`
* `shell/src/main/java/net/runelite/client/config/ModifierlessKeybind.java`
* `shell/src/main/java/net/runelite/client/config/Notification.java`
* `shell/src/main/java/net/runelite/client/config/NotificationSound.java`
* `shell/src/main/java/net/runelite/client/config/Range.java`
* `shell/src/main/java/net/runelite/client/config/RequestFocusType.java`
* `shell/src/main/java/net/runelite/client/config/RuneLiteConfig.java`
* `shell/src/main/java/net/runelite/client/config/RuneScapeProfile.java`
* `shell/src/main/java/net/runelite/client/config/RuneScapeProfileType.java`
* `shell/src/main/java/net/runelite/client/config/Serializer.java`
* `shell/src/main/java/net/runelite/client/config/TooltipPositionType.java`
* `shell/src/main/java/net/runelite/client/config/Units.java`
* `shell/src/main/java/net/runelite/client/config/WarningOnExit.java`

## Copied in Phase 3, step 4b

* `net/runelite/client/plugins/PluginDescriptor.java` - copied as-is.
* `net/runelite/client/plugins/Plugin.java` - copied with two changes: its data
  directory uses `LitePaths.PLUGIN_DATA` (`.9lite/plugin-data`) instead of
  `RuneLite.PLUGIN_DATA`, and `getPluginDirectory()` returns a plain
  `java.nio.file.Path` instead of RuneLite's `Filepath`, dropping the legacy
  directory migration (there are no legacy 9Lite plugin directories).

## Modified upstream file

* `net/runelite/client/ui/ClientUI.java` is RuneLite's file with one change: the
  low-memory dialog no longer links RuneLite's Discord. It now tells the user to
  raise `-Xmx` instead. The `RuneLiteProperties` import was removed with it.

## 9Lite replacements (not RuneLite code)

These files occupy paths RuneLite also uses, but they are written for 9Lite:

* `net/runelite/client/ui/FontManager.java` returns platform fonts instead of
  loading Jagex-derived `runescape*.ttf`.
* `net/runelite/client/ui/OSXFullScreenAdapter.java` is a no-op; RuneLite's
  version needs Apple's JDK-only `com.apple.eawt`.
* `net/runelite/client/config/ConfigManager.java` is 9Lite's own: it persists
  each config group to `9lite-config.json` next to the client and serializes
  `Keybind`/`ModifierlessKeybind` values in RuneLite's `keyCode:modifiers`
  format. RuneLite's version also does profiles and HTTP sync.
* `net/runelite/client/callback/ClientThread.java` is an interface placeholder
  that the RT4 adapter will implement.
* `net/runelite/client/ui/ContainableFrame.java`: `updateContainsInScreen()` is
  now empty. RuneLite calls `FlatNativeWindowsLibrary.setContainInScreen()` there,
  a method that only exists in RuneLite's FlatLaf fork. Stock FlatLaf 3.4 ships
  its own `FlatNativeWindowsLibrary` with no such method, so the call crashed on
  Windows with `NoSuchMethodError`.

## Phase 3, step 3a additions

* Copied resource: `shell/src/main/resources/net/runelite/client/ui/laf/RuneLiteLAF.properties`
  (RuneLite's FlatLaf defaults and style rules; BSD-2-Clause like the rest).
* Modified upstream file: `net/runelite/client/ui/ClientUI.java` no longer loads
  `runelite_128.png`, `runelite_16.png`, `open.png` or `open_rs.png`; it uses the
  generated `LiteIcons` instead.
* 9Lite files: `net/runelite/client/LiteUI.java` (launch entry point),
  `net/runelite/client/ui/LiteNavigation.java` (sidebar entry),
  `net/runelite/client/ui/LiteConfigPanel.java` (annotation-driven settings panel),
  `net/runelite/client/ui/LitePluginListPanel.java` (plugin list and settings),
  `net/runelite/client/plugins/lite/LitePluginManager.java`,
  `net/runelite/client/plugins/lite/CameraConfig.java`,
  `net/runelite/client/plugins/lite/GraphicsConfig.java`,
  `net/runelite/client/plugins/lite/CameraPlugin.java`,
  `net/runelite/client/plugins/lite/GraphicsPlugin.java`,
  `net/runelite/client/LitePaths.java`,
  `net/runelite/client/ui/LiteIcons.java` (window and sidebar icons drawn in
  code), `net/runelite/client/rt4/Rt4ClientAdapter.java` (generated `Client`
  implementation with stub bodies).

## Upstream files not copied

* `config/ConfigClient.java`, `config/ProfileManager.java`, `config/Profiles.java`,
  `config/ConfigInvocationHandler.java` - RuneLite account sync and profile
  storage; 9Lite has no account service.
* `events/InfoBoxMenuClicked.java`, `events/OverlayMenuClicked.java`,
  `events/NpcLootReceived.java`, `events/PlayerLootReceived.java`,
  `events/ServerNpcLoot.java`, `events/WorldsFetch.java` - they need the overlay
  and game packages, which arrive with the overlay work.
* Images, fonts, sounds: none copied. RuneLite logo and splash art are not
  shipped. `ClientUI` still refers to `runelite_128.png` / `runelite_16.png`;
  those resources do not exist yet and 9Lite icons replace them in the
  branding step (the shell is not launched yet).


### RuneLite XP tracker UI helpers (7 files, 2026-11-29)

Copied unmodified from `runelite-master/runelite-client/src/main/java` so the
9Lite XP tracker panel uses RuneLite's own widgets instead of lookalikes:

* `shell/src/main/java/net/runelite/client/ui/SkillColor.java`
* `shell/src/main/java/net/runelite/client/ui/components/DimmableJPanel.java`
* `shell/src/main/java/net/runelite/client/ui/components/ProgressBar.java`
* `shell/src/main/java/net/runelite/client/ui/components/PluginErrorPanel.java`
* `shell/src/main/java/net/runelite/client/ui/components/shadowlabel/JShadowedLabel.java`
* `shell/src/main/java/net/runelite/client/ui/components/shadowlabel/JShadowedLabelUI.java`
* `shell/src/main/java/net/runelite/client/util/QuantityFormatter.java`

They use the already vendored `FontManager`, `ColorScheme` and
`DynamicGridLayout`. No RuneLite skill icon PNGs were copied: those are Jagex
artwork, so `plugins/xptracker/SkillIcons.java` reads the same icons out of the
game's own sprite cache at runtime.

### RuneLite loot tracker price type (1 file, 2026-12-15)

Copied byte-for-byte from
`runelite-master/runelite-client/src/main/java/net/runelite/client/plugins/loottracker/LootTrackerPriceType.java`
with its BSD header:

* `shell/src/main/java/net/runelite/client/plugins/loottracker/LootTrackerPriceType.java`

### RuneLite XP tracker session state (5 files, 2026-11-29)

Copied from the same directory so the panel's numbers and label formats are
RuneLite's own instead of reimplementations:

* `shell/src/main/java/net/runelite/client/plugins/xptracker/XpStateSingle.java`
* `shell/src/main/java/net/runelite/client/plugins/xptracker/XpSnapshotSingle.java`
* `shell/src/main/java/net/runelite/client/plugins/xptracker/XpPanelLabel.java`
* `shell/src/main/java/net/runelite/client/plugins/xptracker/XpProgressBarLabel.java`
* `shell/src/main/java/net/runelite/client/plugins/xptracker/XpGoalTimeType.java`

`XpStateSingle` is the one copy that is **modified**: 9Lite does not persist
sessions, so the save/restore half, `XpSaveSingle` (extracted from
`XpSave.java`), `lastChangeMillis` and the logger were removed, along with the
accessors the tracker never calls. `updateGoals` now takes the level's start
experience and the goal experience directly instead of deriving them, so the
plugin can cap a maxed 2009 skill at 99. The update, action-history, rate and
time-formatting code is unchanged.

`XpStateSingle` uses the already vendored `net.runelite.api.Experience` table.
The panel's own overall icon is drawn in code by `SkillIcons.getOverall()`; the
copy of RuneLite's `skill_icons/overall.png` in this tree (below) is used for
the plugin's sidebar button and list row, not by the panel.

### RuneLite sidebar, toolbar and plugin images (15 files, 2026-11-30, 2026-12-01, 2026-12-09 and 2026-12-15)

Fifteen RuneLite-authored images, copied byte-for-byte, so the sidebar, toolbar,
boost buttons and Loot Tracker view controls are RuneLite's own artwork instead
of lookalikes:

* `shell/src/main/resources/skill_icons/overall.png` (23x22, 20 colours) - the
  XP tracker's overall bar chart, named by
  `@PluginDescriptor(icon = "/skill_icons/overall.png")`.
* `shell/src/main/resources/net/runelite/client/plugins/config/config_icon.png`
  (16x15, 115 colours) - the Configuration gear, loaded by `LiteIcons.CONFIG`.
* `shell/src/main/resources/net/runelite/client/plugins/notes/notes_icon.png`
  (20x17) - the Notes panel's pen-and-paper, named by
  `@PluginDescriptor(icon = "/net/runelite/client/plugins/notes/notes_icon.png")`
  on the 9Lite notes plugin.
* `shell/src/main/resources/net/runelite/client/plugins/loottracker/panel_icon.png`
  (20x20, 41 colours) - the Loot Tracker's coin pile, named by
  `@PluginDescriptor(icon = "/net/runelite/client/plugins/loottracker/panel_icon.png")`
  on the 9Lite loot tracker.
* `shell/src/main/resources/net/runelite/client/plugins/farming/watch.png`
  (16x16 RGBA, md5 `56b19866caf0a2fefdb8eb2cd9bff687`) - the watch that is
  RuneLite's button for its Time Tracking panel, which is where RuneLite keeps
  farming. Copied from
  `runelite-client/src/main/resources/net/runelite/client/plugins/timetracking/watch.png`
  and named by
  `@PluginDescriptor(icon = "/net/runelite/client/plugins/farming/watch.png")`
  on the 9Lite farming plugin, which used to draw the plug (step 407). RuneLite's
  farming tabs themselves take their icons from the game's item images (an
  unidentified ranarr for herbs, a cabbage for allotments), so no item sprite is
  copied here.
* `shell/src/main/resources/net/runelite/client/plugins/screenshot/screenshot.png`
  (16x16 RGBA, md5 `09f222767c4ff7783a8484eed2a05998`) - the camera that is
  RuneLite's button for taking a screenshot, and the Screenshot plugin's list
  row. Copied from
  `runelite-client/src/main/resources/net/runelite/client/plugins/screenshot/screenshot.png`
  and named by `@PluginDescriptor(icon = "/net/runelite/client/plugins/screenshot/screenshot.png")`
  on the 9Lite screenshot plugin (step 664).
* `shell/src/main/resources/net/runelite/client/plugins/boosts/buffed.png`
  (23x22 RGBA, md5 `8ac5c183e19e82d46aebfee615e92f45`) and `debuffed.png`
  (23x22 RGBA, md5 `4ff69633fe6457b040eee44d4423e76b`) - the boost and debuff
  countdown infobox images, loaded by `BoostImages` (step 666). Copied from
  `runelite-client/src/main/resources/net/runelite/client/plugins/boosts/`.
* `shell/src/main/resources/net/runelite/client/plugins/boosts/buffedsmall.png`
  (16x16, md5 `ee21ccec73ee286d00ac8c5ae6f87580`) and `debuffedsmall.png`
  (16x16, md5 `67a2f4210057d0f0cfa38e88c3ad16e1`) - the same two images at the
  compact panel's size, loaded by `BoostImages` (step 666). Copied from the
  same directory; the compact panel's 16 x 16 skill icons are not copied, they
  are the game cache's skill sprites scaled at runtime.
* `shell/src/main/resources/net/runelite/client/plugins/loottracker/single_loot_icon.png`
  (md5 `1da889e450093efb4dd5d817ced595c9`), `grouped_loot_icon.png`
  (md5 `65bf48605b495ee7cad2e3e374db4ebf`), `collapsed.png`
  (md5 `9ad19403cd93b83b86608e92c6fa1039`) and `expanded.png`
  (md5 `7ef02389b48e08d42a72611a240f7460`) - Loot Tracker's grouped/single view
  and collapse/expand buttons, loaded by `LootTrackerPanel` (step 671). Copied
  from `runelite-client/src/main/resources/net/runelite/client/plugins/loottracker/`.
* `shell/src/main/resources/net/runelite/client/plugins/loottracker/back_icon.png`
  (md5 `7062b55003d6a70a9c96193435e6b877`) - Loot Tracker's detail-view back
  arrow, loaded by `LootTrackerPanel` (step 673). Copied from the same directory.

All are RuneLite's own drawings under the BSD-2-Clause licence recorded at the
top of this file; none is Jagex art. No skill sprite PNGs are copied: the
28 `skill_icons/*.png` skill sprites stay out of the tree, and
`plugins/xptracker/SkillIcons` keeps reading those from the game's own sprite
cache at runtime.

`net/runelite/client/ui/LiteIcons.java` (9Lite code) loads the copied images
with `ImageIO`, caches them by path, and draws an equivalent in code when a
resource is missing, so a stripped classpath still shows a button. The icons
for plugins RuneLite has no image for (Camera, Graphics, Ground Items, Tile
Indicators, Key Remapping, Plugins) are drawn in that file and are 9Lite art,
not copies.

### 9Lite's own window icons (6 files, not RuneLite's)

`shell/src/main/resources/net/runelite/client/ui/icons/9lite_16.png`, `_24`, `_32`,
`_48`, `_64` and `_128` are 9Lite artwork, not copies: none of their MD5s matches
RuneLite's `runelite_16.png` or `runelite_128.png` in `runelite-master/`, and RuneLite's
`runelite_splash.png` is not shipped here at all (there is no splash screen in this
build). `LiteIcons.WINDOW_ICONS` hands the set to `ContainableFrame.setIconImages`.

### RuneLite Key Remapping plugin (3 files, 2026-11-29)

Copied from `runelite-master/runelite-client/src/main/java` with their headers:

* `shell/src/main/java/net/runelite/client/plugins/keyremapping/KeyRemappingConfig.java`
* `shell/src/main/java/net/runelite/client/plugins/keyremapping/KeyRemappingPlugin.java`
* `shell/src/main/java/net/runelite/client/plugins/keyremapping/KeyRemappingListener.java`

The remap logic, the keybind config items and the listener's state machine are
RuneLite's. These are the changes that adapt it to RT4:

* `KeyRemappingPlugin` has `enabledByDefault = true`; RuneLite ships the plugin
  off and lets the user turn it on, while 9Lite turns it on so WASD camera
  remapping is live on first launch. `startUp`/`shutDown` are `public` so
  `LitePluginManager` in another package can call them.
* `lockChat`/`unlockChat` call `rt4.ChatInput` (9Lite's replacement for
  RuneLite's `setChatboxInput`/`blockChatInput` script callbacks), and the
  logged-in test is `rt4.PlayerList.self != null` instead of
  `client.getGameState()`.
* `chatboxFocused()` is `ChatInput.isFocused()`, `isDialogOpen()` is
  `ChatInput.isDialogOpen()` (another visible component with a key hook), and
  `isOptionsDialogOpen()` is always false: the RT4 cache has no component that
  marks the options dialog, and that only affects a user-remapped Space key.
* `KeyRemappingListener` takes the typed text from `ChatInput.typedText()`
  instead of the chatbox widget, and does not consume Escape: RT4's chat script
  clears the input itself, RuneLite clears it through the client.

Also changed for the plugin:

* `net/runelite/client/input/KeyManager.java` has a public constructor
  (RuneLite's is package-private) so `LitePluginManager` can own the shell's one
  instance.
* `shell/src/main/java/net/runelite/client/rt4/Rt4KeyBridge.java` is 9Lite's
  stand-in for RuneLite's `ClientMixin`: it hands RT4's AWT key events to the
  `KeyManager`.
* `rt4/ChatInput.java` and the `Keyboard` interceptor hook in `rt4/Keyboard.java`
  are 9Lite code, not RuneLite copies.

## Copied for the tile indicators plugin (step 32)

* `net/runelite/client/plugins/tileindicators/TileIndicatorsConfig.java` - copied
  as-is, BSD-2-Clause header kept (Copyright (c) 2018, Tomas Slusny). It brings
  RuneLite's own option set: the Destination tile, Hovered tile and Current tile
  sections, each with a highlight toggle, a highlight colour (`@Alpha`, so it has
  a transparency slider), a fill colour (`@Alpha`) and a border width. The file
  is the reason the config panel now understands `@ConfigSection`, `@Alpha` and
  `@Range`; the panel itself is 9Lite's own code.
* The plugin (`TileIndicatorsPlugin`) and overlay drawing are 9Lite code: RuneLite
  draws through `Graphics2D` in `TileIndicatorsOverlay`, while 9Lite draws through
  `OverlayGraphics` inside the client's frame.

## Copied for the ground items plugin (step 36)

* `net/runelite/client/plugins/grounditems/GroundItemsConfig.java` - copied
  as-is from RuneLite, BSD-2-Clause header kept. It is the whole option set:
  Highlighted items, Hidden items, Lootbeam, Notifications, Highlight, Menu and
  Misc sections with RuneLite's names, defaults and descriptions.
* The seven config enums it depends on, copied as-is:
  `config/DespawnTimerMode.java`, `config/HighlightTier.java`,
  `config/ItemHighlightMode.java`, `config/MenuHighlightMode.java`,
  `config/OwnershipFilterMode.java`, `config/PriceDisplayMode.java` and
  `config/ValueCalculationMode.java`.
* `ItemThreshold.java`, `ItemList.java` and `MenuEntryWithCount.java` - copied
  as-is; the threshold/list types are what the config panel edits.
* `net/runelite/client/util/WildcardMatcher.java` - copied as-is; it is the
  wildcard match behind the highlighted/hidden item lists.

`GroundItemsPlugin`, `GroundItemsOverlay`, `GroundItem` and `Lootbeam` in the
same package are 9Lite's port of RuneLite's classes onto RT4's API (same
behaviour and settings, drawn through `OverlayGraphics` instead of
`Graphics2D`); they carry the 9Lite header, not RuneLite's.

### Lootbeam model (runtime cache data, 2026-11-30)

No art was copied into this repository for the lootbeam. `Lootbeam.Style.LIGHT`
follows RuneLite's `runelite-client/.../grounditems/Lootbeam.java`: it asks the
client for model **5809** and recolours its face colour **6371** to the item's
colour with `JagexColor.rgbToHSL`. Both values come from RuneLite's source; the
model itself is read at runtime from the game's own model archive
(`client.js5Archive7`), so Jagex's geometry is not redistributed here.

2009scape's cache does not have RuneLite's model under that id: 5809 here is a
hand torch. 9Lite therefore draws the model the cache itself uses for the
Enakhra light-stream object (loc 11079 -> model 10941), and poses it with the
stream's own animation through `SeqType.animateLocSoftware`, the same
`ENAKH_LIGHT_STREAMING` sequence RuneLite uses. `MODERN` resizes that model
because RuneLite's 43330 is in a newer format this client cannot decode. The
model path is off by default (`-D9lite.lootbeamModel=true`); the drawn 2D column
is what ships until the model has been checked on a real GPU.

`tools/rip_model.py` can read the local OSRS cache (`main_file_cache.dat2`,
`main_file_cache.idxN`) to inspect those models; it copies nothing into the
repository. The models it finds are type 2 containers, which this client's
`RawModel` cannot decode, so no OSRS geometry is bundled or loaded.

## Copied for the NPC indicators plugin (step 41)

* `net/runelite/client/plugins/npchighlight/NpcIndicatorsConfig.java` - copied
  from RuneLite and **modified**: the BSD-2-Clause header and copyright
  (Copyright (c) 2018, Tomas Slusny) are kept, and the interface is pruned to
  the options 9Lite implements (NPCs to highlight, Highlight color, Fill color,
  Border width, Highlight tile, Draw names above NPC). Keys, names, descriptions,
  defaults and positions are RuneLite's, so a config carried over from RuneLite
  reads the same. RuneLite's hull/outline, minimap name, menu-highlight,
  respawn-timer and pet options are left out rather than offered and ignored.
* The plugin (`NpcIndicatorsPlugin`) and its drawing are 9Lite code: RuneLite
  draws hulls and outlines through its GPU plugin's model hooks and names
  through `Perspective`; 9Lite projects the NPC's tile and head position with
  the client's own `LiteProjection` and draws through `OverlayGraphics`.

## Anti-aliasing option names (step 108)

* `shell/src/main/java/net/runelite/client/plugins/lite/AntiAliasingMode.java` is
  9Lite code, but its five constants and their labels are RuneLite's
  `net.runelite.client.plugins.gpu.config.AntiAliasingMode`
  (Copyright (c) 2018, Lotto, BSD-2-Clause): `DISABLED`/"Disabled"/0,
  `MSAA_2`/"MSAA x2"/2, `MSAA_4`, `MSAA_8` and `MSAA_16`. Keeping the names means
  a config carried over from RuneLite reads the same and the dropdown reads the
  same. That attribution is also in the file's own header.
* Only the names, labels and sample counts are RuneLite's. The enum body,
  `samples()` and the 9Lite header around them are written here; RuneLite's file
  uses Lombok's `@Getter`/`@RequiredArgsConstructor`, which this project does not
  use.

## Generated data: the item price table (step 46)

* `shell/src/main/resources/net/runelite/client/item/prices.json` is **not in
  this repository** and must not be committed. It is a snapshot of the
  `price_index` table in `2009scape-master/Server/data/eco/grandexchange.db`,
  the local 2009scape server's Grand Exchange database (7323 item ids, about
  78 KB), written on demand by `tools/gen_prices.py`. The path is in
  `.gitignore` for that reason.
* Provenance: the 2009scape tree is licensed **AGPL-3.0**, while this client is
  BSD-2-Clause. The file holds item id to price numbers, not source, and it is
  data about the local server's economy rather than a work copied from the
  program, but it is not RuneLite's or Jagex's price data either. Shipping it in
  the tree would put another project's data under this project's licence, so it
  is generated locally by whoever wants it:

  ```sh
  python3 tools/gen_prices.py
  ```

  Nothing in the repository depends on it existing: with no table the client
  prices every item by high alchemy (60% of the cache's shop value) and keeps
  working.
* What *is* in the tree is `tools/gen_prices.py` (9Lite code, reads a SQLite
  file read-only and writes JSON) and
  `shell/src/main/java/net/runelite/client/item/ItemPrices.java` (9Lite code,
  loads the table from the jar if present). Neither contains that data.
* Nothing is fetched at runtime: the table is read from the jar with
  `ItemPrices` and the client still makes no network connection except to the
  game server.

## Inventory Tags config interface

`shell/src/main/java/net/runelite/client/plugins/inventorytags/InventoryTagsConfig.java`
is RuneLite's `plugins/inventorytags/InventoryTagsConfig.java` (Copyright (c) 2018
kulers, BSD-2-Clause), copied with its header intact. The four display options
(`showTagOutline`, `tagUnderline`, `tagFill`, `fillOpacity`) and their defaults are
RuneLite's, unchanged.

One option is 9Lite's and is marked as such in the file: `taggedItems`, a comma
separated list of item ids, because RuneLite tags from the item's right-click menu
and 9Lite does not own that menu yet. The per-item tag storage (`tag_<item id>` in
the `inventorytags` group, JSON `{"color":"rrggbb"}`) is RuneLite's format, so tags
written by either client are read by the other.

The plugin itself
(`InventoryTagsPlugin.java`) is 9Lite code: RuneLite's overlay draws its tag from
item images it recolours, which this client does not have, so the tag is drawn as an
outline, a fill and an underline inside the slot rectangle the client's own
inventory hit-test uses.

## Door Kicker plugin

`shell/src/main/java/net/runelite/client/plugins/doorkicker/DoorKickerPlugin.java`
is Enriath's Door Kicker plugin-hub plugin (Copyright (c) 2020-2022, Enriath
<ikada@protonmail.ch>, BSD-2-Clause), ported with its copyright header intact.
The original is not in `../runelite-master`: it lives in the plugin-hub entry's
repository, `https://github.com/Enriath/external-plugins` at commit
`9d078ca73f670d14b23bbb776ffd75075bec69f3`, path
`src/main/java/io/hydrox/doorkicker/DoorKickerPlugin.java`, which is what the
plugin-hub's `plugins/door-kicker` file names.

What was kept: the whole behaviour. It watches for an **Open** click whose target
ends in `Door`, keeps the door's scene position, and on the next tick plays the
kick on the local player once the player is within one tile (`Animation 423`, the
unarmed kick, which this cache shares with OSRS - the server's
`WeaponInterface.DEFAULT_ANIMS` has 422 punch, 423 kick, 424 block).

What changed for 2009Lite: the animation is set on `rt4.PlayerList.self` by
resetting the sequence fields `rt4.Player.animate` resets (the injected
`net.runelite.api.Player` of the original does not exist here), bypassing its
priority check exactly as the original's setter does; and the click's plane is
remembered and compared, because RT4's scene coordinates repeat on every level.
There are no settings and no drawing in either version.

## llama.cpp and Qwen2.5-0.5B-Instruct (the bot's language model)

The bot's chat replies come from a small model that runs on the player's own
machine. Two things are shipped for it in `tools/llm/`, both downloadable again
with the same commands:

- **llama.cpp**, release `b13132` of `https://github.com/ggml-org/llama.cpp`, the
  `llama-b13132-bin-ubuntu-x64.tar.gz` build. MIT License, Copyright (c) 2023-2026
  The ggml authors. Unpacked to `tools/llm/llama-b13132/`; only `llama-server`
  and the shared objects it needs are used. No source was copied or changed.
- **Qwen2.5-0.5B-Instruct GGUF**, quantised Q4_K_M,
  `https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF`, file
  `qwen2.5-0.5b-instruct-q4_k_m.gguf`. Apache License 2.0, Copyright (c) 2024
  Alibaba Cloud. Not modified.

The `llama-server` binary and the shared libraries it needs are copied into the
AppImage under `usr/lib/9lite/llm/bin`; the 490 MB weights are not in the image
and are installed into the user's own folder by `tools/fetch-llm-model.sh`.
Neither is part of the client code: the client only talks to `llama-server` on
`127.0.0.1:8099`. `rt4.BotBrain` starts it, and nothing is sent off the machine.
The personality text (`personality.txt`) was written by the project owner and is
not from either project.

## Android client (2026-12-23)

The `android/` app runs the real desktop 9Lite client in an embedded bionic OpenJDK 17
JVM with Caciocavallo. Each reused component keeps its own license:

- **OpenJDK 17 bionic Android runtime** (PojavLauncher/Amethyst mobile build; the staged
  JRE archives `jre17-android-*.tar.xz` are not committed, only used to build the app
  assets). GPLv2 with Classpath Exception; Copyright Oracle and contributors, Android
  port by the PojavLauncher/Boardwalk and Amethyst projects. Source:
  `https://github.com/PojavLauncherTeam/mobile` and
  `https://github.com/AngelAuraMC/Amethyst-Android` / `angelauramc-openjdk-build`.
- **Caciocavallo / Caciocavallo17** (`android/cacio/cacio-tta-9lite.jar`,
  `cacio-shared-SNAPSHOT.jar`, built by `android/cacio/build-cacio-jar.sh` from the patched
  jars of `CodyEdwin/runelite-mobile` and the stock `cacio-tta-1.18.jar`). Caciocavallo is
  GPLv2 with Classpath Exception; Copyright the Caciocavallo project
  (`https://github.com/caciocavallosilano/cacio`). The patched CTCScreen, CTCAndroidInput,
  CTCDesktopPeer and CTCGraphicsEnvironment classes and the `runelite-mobile` patches come
  from `CodyEdwin/runelite-mobile` (LGPL-3.0).
- **Android shim** (`android/shim/`, `android/app/`, `android/app/src/main/jni/`): written
  for 9Lite. Its design follows lessons from `CodyEdwin/runelite-mobile` (LGPL-3.0) and
  `audaro/RuneMobile` (BSD-2-Clause); no source file was copied from either, except the
  stub design noted next.
- **Fake `libawt_xawt.so`** (`android/tools/fake-xawt/xawt_fake.c`): no-op native stubs
  for the AWTs headful X11 symbols the bionic JRE does not ship. Adapted from RuneMobile's
  `xawt_fake.c` (BSD-2-Clause) and `runelite-mobile`'s stub, rewritten for Java 17 and the
  9Lite needed symbols.
- **Desktop jars** packaged into the APK (`shell.jar`, `client-1.2.0.jar` and the runtime
  dependencies from `build/appimage/9Lite.AppDir/usr/lib/9lite/lib`) are the same 9Lite
  build described above; see the other entries in this file.

The patched `sun.awt.PlatformGraphicsInfo` in `android/shim/src-jdkpatch/` is original
code written for 9Lite (replaces the stock Linux class to point at Cacio).

## Xvfb (bundled X server for the bot)

- **Xvfb** (`xorg-x11-server-Xvfb` 21.1.26-1.fc44.x86_64 from Fedora 44),
  packaged in the AppImage under `usr/lib/9lite/xvfb/bin/Xvfb` with its
  non-glibc shared libraries in `usr/lib/9lite/xvfb/lib`, about 1.9 MB in all.
  X.Org server license: MIT and GPL-2.0-only; Copyright the X.Org Foundation and
  contributors, source at `https://gitlab.freedesktop.org/xorg/xserver`.
  The notice and the GPL-2.0-only text are shipped as
  `usr/share/doc/9lite/Xvfb-NOTICE` and `Xvfb-GPL-2.0-only.txt` (copies in
  `tools/appimage/`). The launcher starts Xvfb on a free display when `DISPLAY`
  is unset, because the headless client still needs an X server for AWT
  (step 928; `docs/QUESTIONS.md`, step 421).

## GL4ES (Android HD renderer)

- **GL4ES** (`android/native/gl4es/`), version 1.1.7, commit
  `afa2a3466a91b6e84c284e95e7586107c4cbd869` of `https://github.com/ptitSeb/gl4es`,
  MIT License, Copyright (c) 2014-2021 ptitSeb. Built as `libgl4es.so` for arm64-v8a and
  x86_64 and loaded by `libninegl.so` on Android for HD mode. The license file is kept in
  `android/native/gl4es/LICENSE`.
- Local patches (all in the vendored copy, allowed by the MIT license):
  `src/gl/logs.c` (copy `va_list` before Android logging), `src/gl/arbparser.c` (accept
  bracketed output names and `fNoise[...]` subscripts), `src/gl/oldprogram.c` (defer
  display-list shader creation, null checks and error logs), `src/gl/fpe.c` (fall back to
  normal FPE when an old ARB program is unusable), `src/gl/fpe_shader.c` (avoid duplicate
  `_gl4es_Color` attribute and remove a debug dump). The Android EGL bridge is
  `android/native/ninegl.c` (original 9Lite code).

## Quest Helper (Zoinkwiz/quest-helper)

- **Quest Helper icon and start arrow** (`shell/src/main/resources/net/runelite/client/plugins/questlist/quest_icon.png`, copied from `icon.png`, and `start.png`), from `https://github.com/Zoinkwiz/quest-helper`, BSD-2-Clause License, Copyright (c) 2020, Zoinkwiz and contributors. The quest list row arrow and the plugin sidebar icon use these files. The Quest Helper panel layout and feature set were also matched to that project; see `docs/QUEST_HELPER_PLAN.md`. The license text is also shipped with the plugin resources in `shell/src/main/resources/net/runelite/client/plugins/questlist/QUEST_HELPER_LICENSE.txt`.

Quest Helper license (BSD 2-Clause License):

```
BSD 2-Clause License

Copyright (c) 2020, Zoinkwiz
All rights reserved.

Redistribution and use in source and binary forms, with or without
modification, are permitted provided that the following conditions are met:

1. Redistributions of source code must retain the above copyright notice, this
   list of conditions and the following disclaimer.

2. Redistributions in binary form must reproduce the above copyright notice,
   this list of conditions and the following disclaimer in the documentation
   and/or other materials provided with the distribution.

THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE
FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL
DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR
SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER
CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY,
OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE
OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
```
