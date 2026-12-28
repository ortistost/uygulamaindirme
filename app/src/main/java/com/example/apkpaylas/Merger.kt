package com.example.apkpaylas

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.android.apksig.ApkSigner
import com.reandroid.apk.ApkBundle
import java.io.File
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.PrivateKey
import java.security.cert.X509Certificate

object Merger {
    private const val ALIAS = "apkpaylas"

    fun merge(parts: List<String>, workDir: File, output: File) {
        val input = File(workDir, "parts")
        input.deleteRecursively()
        input.mkdirs()
        parts.forEach { File(it).copyTo(File(input, File(it).name)) }

        val unsigned = File(workDir, "unsigned.apk")
        val bundle = ApkBundle()
        try {
            bundle.loadApkDirectory(input)
            val module = bundle.mergeModules()
            val manifest = module.androidManifest
            // "Parçalar zorunlu" işaretleri kalırsa tek APK kurulmaz
            val splitIds = intArrayOf(0x01010591, 0x0101064e, 0x0101064f)
            for (id in splitIds) {
                manifest.manifestElement.removeAttributesWithId(id)
                manifest.applicationElement.removeAttributesWithId(id)
            }
            manifest.refresh()
            module.writeApk(unsigned)
            module.close()
        } finally {
            bundle.close()
        }

        sign(unsigned, output)
        unsigned.delete()
        input.deleteRecursively()
    }

    private fun sign(input: File, output: File) {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        if (!store.containsAlias(ALIAS)) {
            val generator = KeyPairGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_RSA, "AndroidKeyStore"
            )
            generator.initialize(
                KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_SIGN)
                    .setKeySize(2048)
                    .setDigests(KeyProperties.DIGEST_SHA256, KeyProperties.DIGEST_SHA512)
                    .setSignaturePaddings(KeyProperties.SIGNATURE_PADDING_RSA_PKCS1)
                    .build()
            )
            generator.generateKeyPair()
        }
        val key = store.getKey(ALIAS, null) as PrivateKey
        val cert = store.getCertificate(ALIAS) as X509Certificate
        val signer = ApkSigner.SignerConfig.Builder("key", key, listOf(cert)).build()

        ApkSigner.Builder(listOf(signer))
            .setInputApk(input)
            .setOutputApk(output)
            .setMinSdkVersion(29)
            .setV1SigningEnabled(false)
            .setV2SigningEnabled(true)
            .build()
            .sign()
    }
}
