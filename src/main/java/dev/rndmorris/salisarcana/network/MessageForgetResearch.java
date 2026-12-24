package dev.rndmorris.salisarcana.network;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import thaumcraft.common.Thaumcraft;

public class MessageForgetResearch implements IMessage, IMessageHandler<MessageForgetResearch, IMessage> {

    private List<String> researchKeys;

    public MessageForgetResearch() {}

    public MessageForgetResearch(List<String> researchKeys) {
        this.researchKeys = researchKeys;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.researchKeys = new ArrayList<>();

        while (buf.readableBytes() > 0) {
            this.researchKeys.add(ByteBufUtils.readUTF8String(buf));
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        for (final String key : researchKeys) {
            if (key.isEmpty()) continue;
            ByteBufUtils.writeUTF8String(buf, key);
        }
    }

    @Override
    public IMessage onMessage(MessageForgetResearch message, MessageContext ctx) {
        final var playerResearch = Thaumcraft.proxy.getPlayerKnowledge().researchCompleted
            .get(Minecraft.getMinecraft().thePlayer.getCommandSenderName());

        playerResearch.removeAll(message.researchKeys);

        return null;
    }
}
