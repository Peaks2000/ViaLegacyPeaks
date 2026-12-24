/*
 * This file is part of ViaLegacy - https://github.com/RaphiMC/ViaLegacy
 * Copyright (C) 2020-2026 RK_01/RaphiMC and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package net.raphimc.vialegacy.protocol.classic.c0_28_30toa1_0_15;

import com.viaversion.viaversion.ViaManagerImpl;
import com.viaversion.viaversion.api.Via;
import com.viaversion.viaversion.api.connection.UserConnection;
import com.viaversion.viaversion.api.minecraft.item.DataItem;
import com.viaversion.viaversion.api.minecraft.item.Item;
import com.viaversion.viaversion.api.platform.ViaPlatformLoader;
import com.viaversion.viaversion.api.protocol.packet.Direction;
import com.viaversion.viaversion.api.protocol.packet.State;
import com.viaversion.viaversion.commands.ViaCommandHandler;
import com.viaversion.viaversion.configuration.AbstractViaConfig;
import com.viaversion.viaversion.connection.UserConnectionImpl;
import com.viaversion.viaversion.exception.CancelException;
import com.viaversion.viaversion.platform.NoopInjector;
import com.viaversion.viaversion.platform.UserConnectionViaVersionPlatform;
import com.viaversion.viaversion.protocol.ProtocolPipelineImpl;
import com.viaversion.viaversion.protocol.packet.PacketWrapperImpl;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import net.raphimc.vialegacy.ViaLegacy;
import net.raphimc.vialegacy.ViaLegacyConfig;
import net.raphimc.vialegacy.api.LegacyProtocolVersion;
import net.raphimc.vialegacy.api.data.ItemList1_6;
import net.raphimc.vialegacy.protocol.alpha.a1_0_15toa1_0_16_2.packet.ServerboundPacketsa1_0_15;
import net.raphimc.vialegacy.protocol.alpha.a1_2_3_5_1_2_6tob1_0_1_1_1.provider.AlphaInventoryProvider;
import net.raphimc.vialegacy.protocol.alpha.a1_2_3_5_1_2_6tob1_0_1_1_1.provider.NoOpAlphaInventoryProvider;
import net.raphimc.vialegacy.protocol.classic.c0_28_30toa1_0_15.data.ClassicBlocks;
import net.raphimc.vialegacy.protocol.classic.c0_28_30toa1_0_15.model.ClassicLevel;
import net.raphimc.vialegacy.protocol.classic.c0_28_30toa1_0_15.storage.ClassicLevelStorage;
import net.raphimc.vialegacy.protocol.classic.c0_30cpetoc0_28_30.Protocolc0_30cpeToc0_28_30;
import net.raphimc.vialegacy.protocol.classic.c0_30cpetoc0_28_30.storage.ExtBlockPermissionsStorage;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

public class ClassicPlacementTest {

    private final ClassicLevel level = new ClassicLevel(16, 16, 16);
    private final List<String> replies = new ArrayList<>();
    private int heldItem;

    @Test
    public void testProtocolSevenPlacement() {
        ViaManagerImpl.initAndLoad(new TestPlatform(), new NoopInjector(), new ViaCommandHandler(false), ViaPlatformLoader.NOOP);
        final EmbeddedChannel channel = new EmbeddedChannel();
        try {
            ViaLegacy.init(null, new ViaLegacyConfig(null, Logger.getGlobal()));
            final var manager = Via.getManager().getProtocolManager();
            final var classic = new Protocolc0_28_30Toa1_0_15();
            final var cpe = new Protocolc0_30cpeToc0_28_30();
            manager.registerProtocol(classic, LegacyProtocolVersion.a1_0_15, LegacyProtocolVersion.c0_28toc0_30);
            manager.registerProtocol(cpe, LegacyProtocolVersion.c0_28toc0_30, LegacyProtocolVersion.c0_30cpe);
            Via.getManager().getProviders().use(AlphaInventoryProvider.class, new NoOpAlphaInventoryProvider() {
                @Override
                public Item getHandItem(final UserConnection user) {
                    return new DataItem(ClassicPlacementTest.this.heldItem, (byte) 1, (short) 0, null);
                }
            });

            final UserConnection user = new UserConnectionImpl(channel) {
                @Override
                public void sendRawPacket(final ByteBuf packet) {
                    ClassicPlacementTest.this.replies.add(ByteBufUtil.hexDump(packet));
                    packet.release();
                }
            };
            user.getProtocolInfo().setState(State.PLAY);
            user.getProtocolInfo().setProtocolVersion(LegacyProtocolVersion.a1_0_15);
            user.getProtocolInfo().setServerProtocolVersion(LegacyProtocolVersion.c0_30cpe);
            final ProtocolPipelineImpl pipeline = new ProtocolPipelineImpl(user);
            pipeline.add(classic);
            pipeline.add(cpe);
            user.getStoredObjects().put(ClassicLevelStorage.class, new ClassicLevelStorage(user) {
                @Override
                public ClassicLevel getClassicLevel() {
                    return ClassicPlacementTest.this.level;
                }
            });

            // A stock server accepts protocol 7 but never sends the CPE extension list.
            for (final int item : new int[]{ItemList1_6.BUCKET_WATER, ItemList1_6.BUCKET_LAVA, ClassicBlocks.BEDROCK, ClassicBlocks.GRASS}) {
                assertEquals("", this.place(user, item));
                assertEquals(ClassicBlocks.DIRT, this.level.getBlock(2, 4, 4));
                // Alpha block update at (2, 4, 4) restoring dirt with metadata zero.
                assertEquals(List.of("350000000204000000040300"), this.replies);
            }
            assertEquals("050002000400040101", this.place(user, ClassicBlocks.STONE));
            assertEquals(ClassicBlocks.STONE, this.level.getBlock(2, 4, 4));

            final ExtBlockPermissionsStorage permissions = new ExtBlockPermissionsStorage();
            user.put(permissions);
            assertEquals("050002000400040109", this.place(user, ItemList1_6.BUCKET_WATER));
            assertEquals(ClassicBlocks.STATIONARY_WATER, this.level.getBlock(2, 4, 4));
            permissions.removePlaceable(ClassicBlocks.STATIONARY_WATER);
            assertEquals("", this.place(user, ItemList1_6.BUCKET_WATER));
            assertEquals(ClassicBlocks.DIRT, this.level.getBlock(2, 4, 4));
        } finally {
            channel.finishAndReleaseAll();
            ((ViaManagerImpl) Via.getManager()).destroy();
        }
    }

    private String place(final UserConnection user, final int item) {
        this.heldItem = item;
        this.replies.clear();
        this.level.setBlock(2, 4, 4, ClassicBlocks.DIRT);
        final ByteBuf input = Unpooled.buffer().writeShort(item).writeInt(2).writeByte(3).writeInt(4).writeByte(1);
        final ByteBuf output = Unpooled.buffer();
        try {
            final var wrapper = new PacketWrapperImpl(ServerboundPacketsa1_0_15.USE_ITEM_ON, input, user);
            try {
                user.getProtocolInfo().getPipeline().transform(Direction.SERVERBOUND, State.PLAY, wrapper);
                wrapper.writeToBuffer(output);
            } catch (final CancelException ignored) {
                // No serverbound bytes should be emitted.
            }
            assertFalse(input.isReadable());
            return ByteBufUtil.hexDump(output);
        } finally {
            input.release();
            output.release();
        }
    }

    private static class TestPlatform extends UserConnectionViaVersionPlatform {

        TestPlatform() {
            super(null);
        }

        @Override
        public String getPlatformName() {
            return "Classic placement test";
        }

        @Override
        public String getPlatformVersion() {
            return "tool";
        }

        @Override
        public Logger createLogger(final String name) {
            return Logger.getGlobal();
        }

        @Override
        protected AbstractViaConfig createConfig() {
            return new AbstractViaConfig(null, null) {
                @Override
                public void reload() {
                }
            };
        }

    }

}
