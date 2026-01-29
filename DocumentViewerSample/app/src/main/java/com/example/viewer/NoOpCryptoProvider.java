package com.example.viewer;

/**
 * Dummy implementation for compile/run in sample.
 * Replace with your real crypto-library adapter.
 */
public class NoOpCryptoProvider implements CryptoProvider {
    @Override
    public byte[] decrypt(byte[] encrypted) {
        return encrypted;
    }
}
