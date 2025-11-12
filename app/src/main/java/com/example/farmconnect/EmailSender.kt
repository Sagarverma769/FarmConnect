package com.example.farmconnect

import java.util.Properties
import javax.mail.*
import javax.mail.internet.InternetAddress
import javax.mail.internet.MimeMessage
import kotlin.concurrent.thread

object EmailSender {
    fun sendEmail(to: String, subject: String, body: String, callback: (Boolean) -> Unit) {
        Thread {
            try {
                val props = java.util.Properties().apply {
                    put("mail.smtp.auth", "true")
                    put("mail.smtp.starttls.enable", "true")
                    put("mail.smtp.host", "smtp.gmail.com")
                    put("mail.smtp.port", "587")
                }

                val username = "sanjanachandel82@gmail.com"  // your sender Gmail
                val password = "rmwlplzzltcbwiwx"     // your Gmail app password

                val session = javax.mail.Session.getInstance(props,
                    object : javax.mail.Authenticator() {
                        override fun getPasswordAuthentication(): javax.mail.PasswordAuthentication {
                            return javax.mail.PasswordAuthentication(username, password)
                        }
                    })

                val message = javax.mail.internet.MimeMessage(session).apply {
                    setFrom(javax.mail.internet.InternetAddress(username))
                    setRecipients(
                        javax.mail.Message.RecipientType.TO,
                        javax.mail.internet.InternetAddress.parse(to)
                    )
                    setSubject(subject)
                    setText(body)
                }

                javax.mail.Transport.send(message)
                callback(true)
            } catch (e: Exception) {
                e.printStackTrace()
                callback(false)
            }
        }.start()
    }
}
