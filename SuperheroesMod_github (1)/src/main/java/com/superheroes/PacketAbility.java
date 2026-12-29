package com.superheroes;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public class PacketAbility implements IMessage {
    private int id;

    public PacketAbility() {}

    public PacketAbility(Ability a) {
        id = a.ordinal();
    }

    /** Paquete de activacion de la armadura. */
    public static PacketAbility activate() {
        PacketAbility p = new PacketAbility();
        p.id = -1;
        return p;
    }

    @Override
    public void fromBytes(ByteBuf b) {
        id = b.readByte();
    }

    @Override
    public void toBytes(ByteBuf b) {
        b.writeByte(id);
    }

    public static class Handler implements IMessageHandler<PacketAbility, IMessage> {
        @Override
        public IMessage onMessage(PacketAbility m, MessageContext ctx) {
            if (m.id >= -1 && m.id < Ability.values().length)
                CommonEvents.QUEUE.add(new Object[] { ctx.getServerHandler().playerEntity, m.id < 0 ? null : Ability.values()[m.id] });
            return null;
        }
    }
}
