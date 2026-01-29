package com.example.viewer;

/**
 * Decryption abstraction.
 * You said decryption is handled by another library, so implement this interface
 * using that library and inject it.
 */
public interface CryptoProvider {
    byte[] decrypt(byte[] encrypted) throws Exception;
}
