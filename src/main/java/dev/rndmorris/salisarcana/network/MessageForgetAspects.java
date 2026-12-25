package dev.rndmorris.salisarcana.network;

import java.util.ArrayList;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityClientPlayerMP;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.common.Thaumcraft;
import thaumcraft.common.lib.research.PlayerKnowledge;

public class MessageForgetAspects implements IMessage, IMessageHandler<MessageForgetAspects, IMessage> {

    public static final byte RESET_ACTION = (byte) 0;
    public static final byte RESET_ACTION_ALL = (byte) 1;
    public static final byte FORGET_ACTION = (byte) 2;
    public static final byte FORGET_ACTION_ALL = (byte) 3;

    ArrayList<Aspect> aspectsToReset;

    byte action = 0;

    public MessageForgetAspects() {}

    public MessageForgetAspects(byte action) {
        this.action = action;
    }

    public MessageForgetAspects(ArrayList<Aspect> aspects, byte action) {
        this.action = action;
        aspectsToReset = aspects;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.action = buf.readByte();

        if (this.action == RESET_ACTION || this.action == FORGET_ACTION) {
            this.aspectsToReset = new ArrayList<>();
            while (buf.readableBytes() > 0) {
                Aspect aspect = Aspect.getAspect(ByteBufUtils.readUTF8String(buf));
                if (aspect != null) {
                    this.aspectsToReset.add(aspect);
                }
            }
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeByte(this.action);
        if (this.aspectsToReset != null) {
            for (Aspect aspect : this.aspectsToReset) {
                ByteBufUtils.writeUTF8String(buf, aspect.getTag());
            }
        }
    }

    @Override
    public IMessage onMessage(MessageForgetAspects message, MessageContext ctx) {
        EntityClientPlayerMP player = Minecraft.getMinecraft().thePlayer;
        final PlayerKnowledge playerKnowledge = Thaumcraft.proxy.getPlayerKnowledge();
        final AspectList playerAspects = playerKnowledge.aspectsDiscovered.get(player.getCommandSenderName());

        switch (message.action) {
            case RESET_ACTION -> {
                for (Aspect aspect : message.aspectsToReset) {
                    playerAspects.aspects.put(aspect, 1);
                }
            }
            case RESET_ACTION_ALL -> playerAspects.aspects.replaceAll((k, v) -> 1);
            case FORGET_ACTION -> {
                for (Aspect aspect : message.aspectsToReset) {
                    playerAspects.aspects.remove(aspect);
                }
            }
            case FORGET_ACTION_ALL -> playerAspects.aspects.clear();
        }
        return null;
    }
}
