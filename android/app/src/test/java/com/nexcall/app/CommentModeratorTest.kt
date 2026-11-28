package com.nexcall.app

import com.nexcall.app.core.moderation.CommentModerator
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CommentModeratorTest {

    @Test
    fun allowsObjectiveCommunityComment() {
        val res = CommentModerator.validate("Llaman ofreciendo créditos bancarios sin autorización.")
        assertTrue(res.isAllowed)
    }

    @Test
    fun rejectsPersonalEmailAndAddress() {
        assertFalse(CommentModerator.validate("Escribir a persona@correo.com").isAllowed)
        assertFalse(CommentModerator.validate("Vive en Calle 45 #12-30").isAllowed)
    }

    @Test
    fun rejectsThreatsAndInsults() {
        assertFalse(CommentModerator.validate("Son unos idiotas, los voy a matar").isAllowed)
    }

    @Test
    fun rejectsDocumentNumbers() {
        assertFalse(CommentModerator.validate("Su cédula 1020304050 está registrada").isAllowed)
    }
}
