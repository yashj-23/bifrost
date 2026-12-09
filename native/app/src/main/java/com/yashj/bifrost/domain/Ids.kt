package com.yashj.bifrost.domain

import java.security.SecureRandom

private const val ALPHABET = "0123456789abcdefghijklmnopqrstuvwxyz"
private val random = SecureRandom()

/** A 10-character base36 id, every character equally likely (as src/domain/ids.ts). */
fun newId(): Id = buildString { repeat(10) { append(ALPHABET[random.nextInt(ALPHABET.length)]) } }
