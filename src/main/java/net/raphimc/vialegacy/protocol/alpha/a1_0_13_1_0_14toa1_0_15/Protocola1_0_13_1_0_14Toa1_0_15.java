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
package net.raphimc.vialegacy.protocol.alpha.a1_0_13_1_0_14toa1_0_15;

import com.viaversion.viaversion.api.connection.UserConnection;
import com.viaversion.viaversion.api.protocol.packet.PacketWrapper;
import com.viaversion.viaversion.api.type.Types;
import net.raphimc.vialegacy.api.protocol.StatelessProtocol;
import net.raphimc.vialegacy.api.splitter.PreNettySplitter;
import net.raphimc.vialegacy.protocol.alpha.a1_0_13_1_0_14toa1_0_15.packet.ClientboundPacketsa1_0_13;
import net.raphimc.vialegacy.protocol.alpha.a1_0_13_1_0_14toa1_0_15.packet.ServerboundPacketsa1_0_13;
import net.raphimc.vialegacy.protocol.alpha.a1_0_13_1_0_14toa1_0_15.storage.PendingTeleportStorage;
import net.raphimc.vialegacy.protocol.alpha.a1_0_13_1_0_14toa1_0_15.storage.PlayerEntityStorage;
import net.raphimc.vialegacy.protocol.alpha.a1_0_15toa1_0_16_2.packet.ClientboundPacketsa1_0_15;
import net.raphimc.vialegacy.protocol.alpha.a1_0_15toa1_0_16_2.packet.ServerboundPacketsa1_0_15;
import net.raphimc.vialegacy.protocol.beta.b1_7_0_3tob1_8_0_1.types.Typesb1_7_0_3;

public class Protocola1_0_13_1_0_14Toa1_0_15 extends StatelessProtocol<ClientboundPacketsa1_0_13, ClientboundPacketsa1_0_15, ServerboundPacketsa1_0_13, ServerboundPacketsa1_0_15> {

    private static final int PLAYER_EYE_HEIGHT = Math.round(1.62F * 32F);

    public Protocola1_0_13_1_0_14Toa1_0_15() {
        super(ClientboundPacketsa1_0_13.class, ClientboundPacketsa1_0_15.class, ServerboundPacketsa1_0_13.class, ServerboundPacketsa1_0_15.class);
    }

    @Override
    protected void registerPackets() {
        this.registerClientbound(ClientboundPacketsa1_0_13.MOVE_PLAYER_POS, this::handleTeleport);
        this.registerClientbound(ClientboundPacketsa1_0_13.PLAYER_POSITION, this::handleTeleport);
        this.registerClientbound(ClientboundPacketsa1_0_13.ADD_PLAYER, wrapper -> {
            final int entityId = wrapper.passthrough(Types.INT); // entity id
            wrapper.passthrough(Typesb1_7_0_3.STRING); // name
            wrapper.passthrough(Types.INT); // x
            wrapper.write(Types.INT, wrapper.read(Types.INT) - PLAYER_EYE_HEIGHT); // y

            wrapper.user().get(PlayerEntityStorage.class).add(entityId);
        });
        this.registerClientbound(ClientboundPacketsa1_0_13.REMOVE_ENTITIES, wrapper -> {
            final int entityId = wrapper.passthrough(Types.INT); // entity id

            wrapper.user().get(PlayerEntityStorage.class).remove(entityId);
        });
        this.registerClientbound(ClientboundPacketsa1_0_13.TELEPORT_ENTITY, wrapper -> {
            final int entityId = wrapper.passthrough(Types.INT); // entity id
            wrapper.passthrough(Types.INT); // x
            if (wrapper.user().get(PlayerEntityStorage.class).contains(entityId)) {
                wrapper.write(Types.INT, wrapper.read(Types.INT) - PLAYER_EYE_HEIGHT); // y
            }
        });
        this.registerServerbound(ServerboundPacketsa1_0_15.MOVE_PLAYER_POS, this::handleMovement);
        this.registerServerbound(ServerboundPacketsa1_0_15.MOVE_PLAYER_POS_ROT, this::handleMovement);
        this.cancelServerbound(ServerboundPacketsa1_0_15.SWING);
    }

    private void handleTeleport(final PacketWrapper wrapper) {
        final double x = wrapper.passthrough(Types.DOUBLE); // x
        final double stance = wrapper.passthrough(Types.DOUBLE); // stance
        wrapper.write(Types.DOUBLE, stance - 1.62F); // y
        final double z = wrapper.passthrough(Types.DOUBLE); // z

        wrapper.user().get(PendingTeleportStorage.class).set(x, stance, z);
    }

    private void handleMovement(final PacketWrapper wrapper) {
        final double x = wrapper.passthrough(Types.DOUBLE); // x
        final double y = wrapper.passthrough(Types.DOUBLE); // y
        wrapper.read(Types.DOUBLE); // stance
        final double z = wrapper.passthrough(Types.DOUBLE); // z

        // The client sends the y position of its feet, except for confirming a teleport, where it sends back the unmodified position from the server.
        // The server ignores all movement until it receives that exact position.
        final PendingTeleportStorage pendingTeleport = wrapper.user().get(PendingTeleportStorage.class);
        if (pendingTeleport.confirm(x, y + 1.62F, z)) {
            wrapper.set(Types.DOUBLE, 0, pendingTeleport.getX());
            wrapper.set(Types.DOUBLE, 1, pendingTeleport.getStance());
            wrapper.set(Types.DOUBLE, 2, pendingTeleport.getZ());
        }
    }

    @Override
    public void init(final UserConnection userConnection) {
        userConnection.put(new PreNettySplitter(Protocola1_0_13_1_0_14Toa1_0_15.class, ClientboundPacketsa1_0_13::getPacket));

        userConnection.put(new PendingTeleportStorage());
        userConnection.put(new PlayerEntityStorage());
    }

}
