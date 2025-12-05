# Edupilot Agent: Your AI Study Companion

## What is Edupilot?

**Edupilot** is an intelligent AI agent designed to help you learn anything faster and more effectively. Think of it as a personal tutor that reads your textbooks, notes, and lecture slides, and then creates a customized learning plan just for you.

Instead of just searching the web, Edupilot builds a knowledge base from **your** specific materials (PDFs, images, text) and uses advanced AI (Gemini 2.5) to teach you the concepts, answer your questions, and even find relevant diagrams to explain difficult topics.

---

## How to Use It: A Step-by-Step Guide

### 1. Create a Project
Start by creating a "Project" for the subject you want to learn.
*   *Example:* "Advanced Java Programming" or "History of Ancient Rome".

### 2. Add Your Sources
Feed the agent the materials you want to learn from.
*   **Files:** Upload PDFs, Word docs, or text files.
*   **Images:** Upload diagrams or photos of whiteboard notes.
*   **Text:** Paste raw text directly.
*   *Why?* The agent uses these to ensure everything it teaches you is relevant to your specific course or goal.

### 3. Generate a Syllabus
Once your sources are added, click **"Generate Syllabus"**.
*   The agent analyzes all your uploaded documents.
*   It creates a structured, step-by-step syllabus (chapters and topics) tailored to the content found in your files.

### 4. Start Learning
Click on any topic in the generated syllabus (e.g., "Chapter 1: Introduction").
*   The agent enters **"Tutor Mode"**.
*   It explains the topic in detail, using analogies and examples.
*   It automatically searches for and embeds relevant images/diagrams to help you visualize the concept.

### 5. Chat & Ask Questions
Stuck on a concept? Just ask!
*   Use the **Chat** feature to ask specific questions like *"Can you explain that code snippet again?"* or *"How does this relate to the previous chapter?"*
*   The agent answers using context from your uploaded files and the current lesson.

---

## Example Scenario: Learning "Introduction to Python"

Imagine you are a student with a lecture PDF (`lecture1.pdf`) and some notes (`notes.txt`).

### Step 1: The Setup
You create a project called **"Python 101"** and upload your two files.

### Step 2: The Syllabus (Agent Output)
The agent reads your files and produces this structure:
```json
{
  "title": "Python 101",
  "modules": [
    {
      "title": "Module 1: Basics",
      "topics": ["Variables", "Data Types", "Input/Output"]
    },
    {
      "title": "Module 2: Control Flow",
      "topics": ["If/Else Statements", "For Loops", "While Loops"]
    }
  ]
}
```

### Step 3: The Lesson (Agent Response)
You click on **"Variables"**. The agent responds:
> **Topic: Variables in Python**
>
> Think of a variable like a labeled box where you can store data. In Python, you don't need to declare the type of the box beforehand.
>
> **Example:**
> ```python
> x = 5       # An integer box
> name = "Adhil" # A string box
> ```
>
> *[Agent embeds an image of a box diagram showing variable assignment]*
>
> **Key Concept:** Python is dynamically typed, meaning the 'box' changes shape based on what you put in it.

### Step 4: The Chat (User Interaction)
**You ask:** "Wait, what happens if I try to add a number to a string?"
**Agent Answers:**
> That will cause a `TypeError`. Python doesn't know how to mathematically add a word to a number. You need to convert the number to a string first using `str()`.
>
> *Correct way:* `print("Age: " + str(25))`

---

## Technical Overview (For Developers)

If you are a developer looking to understand the code, here is how the system works under the hood.

### Core Components
*   **`EdupilotAgent` (Controller):** Manages the application state, handles file uploads (`uploads/` directory), and coordinates between the user and the AI.
*   **`GeminiAgent` (AI Wrapper):** A wrapper around Google's Gemini 2.5 models. It handles session persistence and streaming responses.

### AI Models Used
1.  **Gemini 2.5 Pro (The Architect & Tutor):**
    *   Used for **Syllabus Generation**: Reads heavy documentation to build the course structure.
    *   Used for **Topic Learning**: Generates detailed tutorials and performs reasoning.
2.  **Gemini 2.5 Flash (The Chatbot):**
    *   Used for **Chat**: Optimized for fast, low-latency responses to user questions.

### Key Features
*   **Multi-Modal Inputs:** Can read text and images.
*   **Tool Use:**
    *   **Google Search:** For fact-checking.
    *   **Image Search:** Custom tool (`Tools.kt`) to find educational visuals.
*   **System Instructions:** The agent's behavior is defined in markdown files:
    *   `instructions/syllabus.mapping.md` (Syllabus rules)
    *   `instructions/learn.md` (Teaching style)
    *   `instructions/chat.md` (Chat personality)
