package com.uzairansar.hermesgo.ui

import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HermesGoDeepLinkTest {
    @Test
    fun debugKanbanLabHasAnExplicitHiddenDeepLink() {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("hermes-agent://kanban-lab"))

        assertEquals("kanban-lab", intent.hermesgoRoute())
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        assertEquals(
            "com.uzairansar.hermesgo.MainActivity",
            intent.resolveActivity(context.packageManager)?.className,
        )
    }

    @Test
    fun debugKanbanLabAcceptsOnlyKnownFixtureScenarios() {
        assertEquals(
            "kanban-lab?scenario=dense",
            Intent(Intent.ACTION_VIEW, Uri.parse("hermes-agent://kanban-lab?scenario=dense")).hermesgoRoute(),
        )
        assertEquals(
            "kanban-lab?scenario=offline",
            Intent(Intent.ACTION_VIEW, Uri.parse("hermes-agent://kanban-lab?scenario=offline")).hermesgoRoute(),
        )
        assertEquals(
            "kanban-lab?scenario=delayed",
            Intent(Intent.ACTION_VIEW, Uri.parse("hermes-agent://kanban-lab?scenario=delayed")).hermesgoRoute(),
        )
        assertEquals(
            "kanban-lab",
            Intent(Intent.ACTION_VIEW, Uri.parse("hermes-agent://kanban-lab?scenario=unknown")).hermesgoRoute(),
        )
    }

    @Test
    fun iosSessionLinkRoutesToTheAndroidChatScreen() {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("hermes-agent://session?id=session 123"))

        assertEquals("chat/session%20123", intent.hermesgoRoute())
    }

    @Test
    fun sessionLinkAcceptsSnakeCaseIdentifiersAndServerId() {
        val intent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("hermes-agent://session?session_id=s-1&server_id=server-2"),
        )

        assertEquals("chat/s-1", intent.hermesgoRoute())
        assertEquals("server-2", intent.hermesgoServerId())
    }

    @Test
    fun existingAndroidChatLinkRemainsCompatible() {
        val intent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("hermes-agent://chat?sessionId=s-1&serverId=server-1"),
        )

        assertEquals("chat/s-1", intent.hermesgoRoute())
        assertEquals("server-1", intent.hermesgoServerId())
    }

    @Test
    fun invalidSessionLinksDoNotCreateAChatRoute() {
        assertNull(Intent(Intent.ACTION_VIEW, Uri.parse("hermes-agent://session")).hermesgoRoute())
        assertNull(Intent(Intent.ACTION_VIEW, Uri.parse("https://session?id=s-1")).hermesgoRoute())
    }
}
