package com.superheroes;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public class PacketSync implements IMessage {
    /** Copia en el cliente, solo para el HUD. */
    public static volatile int mark = -1, scan;
    /** -1 inactiva, mayor que 0 ticks de arranque restantes, 0 encendida. */
    public static volatile int boot = -1;
    public static volatile float energy;
    public static volatile boolean cannon;

    private int m, s, bt;
    private float e;
    private boolean c;

    public PacketSync() {}

    public PacketSync(int mark, float energy, int scan, boolean cannon, int bootTicks) {
        bt = bootTicks;
        m = mark;
        e = energy;
        s = scan;
        c = cannon;
    }

    @Override
    public void fromBytes(ByteBuf b) {
        m = b.readByte();
        e = b.readFloat();
        s = b.readShort();
        c = b.readBoolean();
        bt = b.readByte();
    }

    @Override
    public void toBytes(ByteBuf b) {
        b.writeByte(m);
        b.writeFloat(e);
        b.writeShort(s);
        b.writeBoolean(c);
        b.writeByte(bt);
    }

    public static class Handler implements IMessageHandler<PacketSync, IMessage> {
        @Override
        public IMessage onMessage(PacketSync p, MessageContext ctx) {
            mark = p.m;
            energy = p.e;
            scan = p.s;
            cannon = p.c;
            boot = p.bt;
            return null;
        }
    }
}
