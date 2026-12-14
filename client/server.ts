import express from 'express';
import dotenv from 'dotenv';
import path from 'path';
import { fileURLToPath } from 'url';
import { GoogleGenAI, Type } from '@google/genai';

dotenv.config();

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

const app = express();
const port = parseInt(process.env.PORT || '3000', 10);
const isProd = process.env.NODE_ENV === 'production';

app.use(express.json({ limit: '15mb' }));
app.use(express.static(path.resolve(__dirname, 'public')));

// Server-side Gemini AI client initialization
const getGenAI = () => {
  const apiKey = process.env.GEMINI_API_KEY;
  if (!apiKey) {
    console.warn('GEMINI_API_KEY is not set in environment.');
  }
  return new GoogleGenAI({
    apiKey: apiKey || '',
    httpOptions: {
      headers: {
        'User-Agent': 'aistudio-build',
      },
    },
  });
};

// API: Health Check
app.get('/api/health', (_req, res) => {
  res.json({
    status: 'ok',
    service: 'StandNote 2.0 API Server',
    geminiConfigured: Boolean(process.env.GEMINI_API_KEY),
    springBootTarget: process.env.VITE_API_BASE_URL || '/api/v1',
    rbacEnforcement: 'server-authoritative',
  });
});

// ==========================================
// SPRING BOOT BACKEND PROXY SUBSYSTEM (/api/v1)
// ==========================================
const SPRING_BOOT_BASE_URL =
  process.env.VITE_API_BASE_URL || 'http://localhost:8080/api/v1';

// Proxy all /api/v1 calls to the authoritative Spring Boot REST API
app.use('/api/v1', async (req, res) => {
  const targetUrl = `${SPRING_BOOT_BASE_URL.replace(/\/+$/, '')}${req.url}`;
  try {
    const headers: Record<string, string> = {};
    for (const [k, v] of Object.entries(req.headers)) {
      if (k !== 'host' && k !== 'connection' && v) {
        headers[k] = Array.isArray(v) ? v.join(',') : v;
      }
    }

    const options: RequestInit = {
      method: req.method,
      headers,
    };

    if (
      ['POST', 'PUT', 'PATCH', 'DELETE'].includes(req.method) &&
      req.body &&
      Object.keys(req.body).length > 0
    ) {
      options.body = JSON.stringify(req.body);
      headers['content-type'] = 'application/json';
    }

    const response = await fetch(targetUrl, options);
    const data = await response.text();

    res.status(response.status);
    response.headers.forEach((val, key) => {
      if (key !== 'transfer-encoding' && key !== 'content-encoding') {
        res.setHeader(key, val);
      }
    });
    res.send(data);
  } catch (err: any) {
    res.status(502).json({
      timestamp: new Date().toISOString(),
      status: 502,
      error: 'Bad Gateway',
      message: `Failed to proxy request to Spring Boot backend at ${SPRING_BOOT_BASE_URL}: ${err.message}`,
      path: req.originalUrl,
    });
  }
});

// API: Live Gemini Summarization Endpoint
app.post('/api/gemini/summarize', async (req, res) => {
  try {
    const { transcriptText, meetingTitle, duration } = req.body;
    if (!transcriptText || typeof transcriptText !== 'string') {
      res.status(400).json({ error: 'transcriptText is required.' });
      return;
    }

    const ai = getGenAI();
    const prompt = `You are the executive summarizer for StandNote 2.0. Analyze the following meeting transcript.
Meeting Title: ${meetingTitle || 'Engineering & Strategy Standup'}
Duration: ${duration || '42 minutes'}

Transcript:
${transcriptText}

Extract:
1. An executive summary (2-3 crisp, high-signal paragraphs).
2. Key discussion points (bulleted themes).
3. Concrete decisions agreed upon by the attendees.
4. Open questions or concerns raised that need resolution.
5. Action items with clear tasks, assigned participants, priority (high, medium, low), and suggested due dates.`;

    const response = await ai.models.generateContent({
      model: 'gemini-3.8-flash',
      contents: prompt,
      config: {
        responseMimeType: 'application/json',
        responseSchema: {
          type: Type.OBJECT,
          properties: {
            executiveSummary: {
              type: Type.STRING,
              description: 'Clear, editorial executive summary of the meeting.',
            },
            keyPoints: {
              type: Type.ARRAY,
              items: { type: Type.STRING },
              description: 'Key themes and topics discussed in depth.',
            },
            decisions: {
              type: Type.ARRAY,
              items: { type: Type.STRING },
              description: 'Decisions finalized during this session.',
            },
            questionsRaised: {
              type: Type.ARRAY,
              items: { type: Type.STRING },
              description: 'Unresolved questions or pending clarifications.',
            },
            actionItems: {
              type: Type.ARRAY,
              items: {
                type: Type.OBJECT,
                properties: {
                  task: { type: Type.STRING },
                  assignee: { type: Type.STRING },
                  priority: { type: Type.STRING },
                  dueDate: { type: Type.STRING },
                },
                required: ['task', 'assignee', 'priority'],
              },
            },
          },
          required: ['executiveSummary', 'keyPoints', 'decisions', 'questionsRaised', 'actionItems'],
        },
      },
    });

    const parsed = JSON.parse(response.text || '{}');
    res.json({
      success: true,
      data: parsed,
    });
  } catch (error: any) {
    console.error('Gemini API Error:', error);
    res.status(500).json({
      success: false,
      error: error?.message || 'Failed to generate meeting analysis via Gemini.',
    });
  }
});

// Setup Vite middlewares in development or static serving in production
async function startServer() {
  if (!isProd) {
    const { createServer: createViteServer } = await import('vite');
    const vite = await createViteServer({
      server: { middlewareMode: true },
      appType: 'spa',
    });
    app.use(vite.middlewares);
  } else {
    const distPath = path.resolve(__dirname, 'dist');
    app.use(express.static(distPath));
    app.get('*', (_req, res) => {
      res.sendFile(path.resolve(distPath, 'index.html'));
    });
  }

  app.listen(port, '0.0.0.0', () => {
    console.log(`StandNote 2.0 full-stack server running on port ${port} (mode: ${isProd ? 'production' : 'development'})`);
  });
}

startServer();
