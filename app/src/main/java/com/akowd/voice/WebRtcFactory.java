package com.akowd.voice;
import android.content.Context;
import android.media.MediaRecorder;
import org.webrtc.PeerConnectionFactory;
import org.webrtc.audio.JavaAudioDeviceModule;
public final class WebRtcFactory {
  private WebRtcFactory() {}
  public static PeerConnectionFactory create(Context context) {
    PeerConnectionFactory.initialize(
        PeerConnectionFactory.InitializationOptions.builder(context)
            .createInitializationOptions());
    JavaAudioDeviceModule adm = JavaAudioDeviceModule.builder(context)
        .setUseHardwareAcousticEchoCanceler(true)
        .setUseHardwareNoiseSuppressor(true)
        .setAudioSource(MediaRecorder.AudioSource.VOICE_COMMUNICATION)
        .createAudioDeviceModule();
    return PeerConnectionFactory.builder()
        .setAudioDeviceModule(adm)
        .createPeerConnectionFactory();
  }
}
