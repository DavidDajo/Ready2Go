package com.example.ready2gobackend.service;

public interface QrCodeService {

    // PNG image of a QR code that encodes the given text
    byte[] toPng(String text, int sizePx);
}
