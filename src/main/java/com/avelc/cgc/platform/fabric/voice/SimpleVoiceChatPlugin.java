package com.avelc.cgc.platform.fabric.voice;

import de.maxhenkel.voicechat.api.VoicechatApi;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;

public class SimpleVoiceChatPlugin implements VoicechatPlugin {
    public static final String PLUGIN_ID = "cgc_replay";

    @Override
    public String getPluginId() {
        return PLUGIN_ID;
    }

    @Override
    public void initialize(VoicechatApi api) {
        if (api instanceof VoicechatServerApi serverApi) {
            SVCRecordingAdapter.getInstance().setVoicechatServerApi(serverApi);
            System.out.println("[CGC-Replay] Simple Voice Chat API successfully initialized.");
        }
    }

    @Override
    public void registerEvents(EventRegistration registration) {
        registration.registerEvent(MicrophonePacketEvent.class, event -> {
            SVCRecordingAdapter.getInstance().handleMicrophonePacket(event);
        });
    }
}
