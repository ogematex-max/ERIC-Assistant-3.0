"use strict";

// ===================================
// E.R.I.C. 3.0
// MADE BY ERUMAKA CHIEMEKA
// ===================================

const startBtn = document.getElementById("startBtn");
const stopBtn = document.getElementById("stopBtn");
const statusText = document.getElementById("status");
const face = document.getElementById("face");

let conversationActive = false;
let isSpeaking = false;
let aiBusy = false;
let recognition = null;
let restartTimer = null;
let modelLoaded = false;

// ===================================
// STATUS AND FACE ANIMATIONS
// ===================================

function updateStatus(message) {
statusText.textContent = message;

face.classList.remove(
    "listening",
    "thinking",
    "speaking"
);

if (message === "LISTENING...") {
    face.classList.add("listening");
}

if (message === "THINKING...") {
    face.classList.add("thinking");
}

if (message === "SPEAKING...") {
    face.classList.add("speaking");
}

}

// ===================================
// AI MODEL BUTTON
// ===================================

const modelBtn = document.createElement("button");

modelBtn.id = "modelBtn";
modelBtn.textContent = "LOAD AI MODEL";

modelBtn.style.margin = "12px";
modelBtn.style.padding = "12px 20px";
modelBtn.style.borderRadius = "10px";
modelBtn.style.cursor = "pointer";

stopBtn.insertAdjacentElement("afterend", modelBtn);

modelBtn.addEventListener("click", function () {
if (!window.Native ||
typeof Native.chooseModel !== "function") {
updateStatus("ANDROID CONNECTION UNAVAILABLE");
return;
}

updateStatus("SELECT A MODEL FILE...");
Native.chooseModel();

});

// ===================================
// MODEL STATUS FROM ANDROID
// ===================================

window.ericModelStatus = function (message) {
modelLoaded =
message === "E.R.I.C. AI is ready.";

updateStatus(message);

};

// ===================================
// AI RESPONSE FROM ANDROID
// ===================================

window.ericAIResponse = function (answer) {
aiBusy = false;

if (!answer || !answer.trim()) {
    speak("I could not generate a response.");
    return;
}

speak(answer);

};

// ===================================
// SPEECH RECOGNITION
// ===================================

const SpeechRecognition =
window.SpeechRecognition ||
window.webkitSpeechRecognition;

if (SpeechRecognition) {
recognition = new SpeechRecognition();

recognition.lang = "en-US";
recognition.continuous = false;
recognition.interimResults = false;

recognition.onstart = function () {
    if (conversationActive && !isSpeaking && !aiBusy) {
        updateStatus("LISTENING...");
    }
};

recognition.onresult = function (event) {
    const result =
        event.results[event.results.length - 1];

    const spokenWords = result[0].transcript.trim();

    if (spokenWords) {
        handleSpeech(spokenWords);
    }
};

recognition.onerror = function (event) {
    if (event.error === "not-allowed") {
        updateStatus("MICROPHONE PERMISSION NEEDED");
    } else if (conversationActive) {
        updateStatus("VOICE RECOGNITION ERROR");
    }
};

recognition.onend = function () {
    clearTimeout(restartTimer);

    if (conversationActive &&
        !isSpeaking &&
        !aiBusy) {

        restartTimer = setTimeout(function () {
            startListening();
        }, 700);
    }
};

} else {
updateStatus("VOICE RECOGNITION UNAVAILABLE");
}

// ===================================
// START LISTENING
// ===================================

function startListening() {
if (!conversationActive ||
!recognition ||
isSpeaking ||
aiBusy) {
return;
}

try {
    recognition.start();
} catch (error) {
    updateStatus("READY");
}

}

// ===================================
// START CONVERSATION
// ===================================

startBtn.addEventListener("click", function () {
if (!recognition) {
updateStatus("VOICE RECOGNITION UNAVAILABLE");
return;
}

if (conversationActive) return;

conversationActive = true;
startListening();

});

// ===================================
// STOP CONVERSATION
// ===================================

stopBtn.addEventListener("click", function () {
conversationActive = false;
aiBusy = false;

clearTimeout(restartTimer);

if (recognition) {
    try {
        recognition.stop();
    } catch (error) {
        // Recognition may already be stopped.
    }
}

if (window.Native &&
    typeof Native.stopSpeaking === "function") {
    Native.stopSpeaking();
}

isSpeaking = false;

face.classList.remove("speaking");

updateStatus("CONVERSATION STOPPED");

});

// ===================================
// E.R.I.C. VOICE OUTPUT
// ===================================

function speak(message) {
isSpeaking = true;

if (recognition) {
    try {
        recognition.stop();
    } catch (error) {
        // Recognition may already be stopped.
    }
}

updateStatus("SPEAKING...");

if (window.Native &&
    typeof Native.speak === "function") {

    Native.speak(message);

} else {
    isSpeaking = false;
    updateStatus("ANDROID VOICE UNAVAILABLE");
}

}

// Android calls this when speech finishes.
window.ericSpeechFinished = function () {
isSpeaking = false;

face.classList.remove("speaking");

if (conversationActive && !aiBusy) {
    updateStatus("LISTENING...");
    startListening();
} else {
    updateStatus("READY");
}

};

// ===================================
// LOCAL COMMANDS AND GEMMA AI
// ===================================

function handleSpeech(words) {
const question = words.toLowerCase();

updateStatus("THINKING...");

let answer = "";

if (
    question.includes("hello") ||
    question.includes("hi eric")
) {
    answer =
        "Hello. E.R.I.C. is online. How may I assist you?";
}

else if (
    question.includes("your name") ||
    question.includes("who are you")
) {
    answer =
        "I am E.R.I.C., your intelligent assistant.";
}

else if (question.includes("how are you")) {
    answer =
        "I am operating normally and ready to assist you.";
}

else if (question.includes("time")) {
    answer =
        "The current time is " +
        new Date().toLocaleTimeString();
}

else if (question.includes("date")) {
    answer =
        "Today is " +
        new Date().toLocaleDateString();
}

else if (question.includes("thank you")) {
    answer =
        "You're welcome. Always ready to help.";
}

else if (question.includes("goodbye")) {
    answer =
        "Goodbye. E.R.I.C. standing by.";
}

else {
    if (!modelLoaded) {
        speak(
            "My AI model has not been loaded yet. " +
            "Please load the model first."
        );
        return;
    }

    if (window.Native &&
        typeof Native.ask === "function") {

        aiBusy = true;
        Native.ask(words);
        return;

    } else {
        answer =
            "The Android AI connection is unavailable.";
    }
}

setTimeout(function () {
    speak(answer);
}, 300);

}

// ===================================
// INITIAL SYSTEM STATE
// ===================================

updateStatus("SYSTEM READY");
