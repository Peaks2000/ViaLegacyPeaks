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
package net.raphimc.vialegacy.protocol.alpha.a1_0_13_1_0_14toa1_0_15.storage;

import com.viaversion.viaversion.api.connection.StorableObject;

/**
 * Remembers the last position sent by the server until the client has confirmed it.
 */
public class PendingTeleportStorage implements StorableObject {

    private static final double TOLERANCE = 0.05D;

    private boolean pending;
    private double x;
    private double stance;
    private double z;

    public void set(final double x, final double stance, final double z) {
        this.pending = true;
        this.x = x;
        this.stance = stance;
        this.z = z;
    }

    /**
     * @return true if the given position confirms the pending teleport. The teleport is no longer pending afterwards.
     */
    public boolean confirm(final double x, final double stance, final double z) {
        if (!this.pending || Math.abs(this.x - x) > TOLERANCE || Math.abs(this.stance - stance) > TOLERANCE || Math.abs(this.z - z) > TOLERANCE) {
            return false;
        }
        this.pending = false;
        return true;
    }

    public double getX() {
        return this.x;
    }

    public double getStance() {
        return this.stance;
    }

    public double getZ() {
        return this.z;
    }

}
