package officemate.chat.controller;

import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import officemate.chat.service.ChatService;
import officemate.chat.dto.ChatRequest;
import officemate.chat.dto.ChatHistoryMessage;
import java.util.List;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.UUID;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @GetMapping("/ask")
    public String ask(@Valid @ModelAttribute ChatRequest request, HttpServletRequest http) {
        return chatService.ask(conversationId(http), request.question());
    }

    @GetMapping("/history")
    public List<ChatHistoryMessage> history(HttpServletRequest http) {
        return chatService.history(conversationId(http));
    }

    private String conversationId(HttpServletRequest http) {
        Principal user = http.getUserPrincipal();
        if (user != null) {
            return "user:" + user.getName();
        }

        HttpSession session = http.getSession();
        synchronized (session) {
            String id = (String) session.getAttribute("chat.conversationId");
            if (id == null) {
                id = "guest:" + UUID.randomUUID();
                session.setAttribute("chat.conversationId", id);
            }
            return id;
        }
    }
}
