import { useState, useEffect } from 'react';
import { ClassroomDetail, SessionData, TeacherBadge } from './types';
import { api } from './api/client';
import { Navbar } from './components/Navbar';
import { TeacherSetupView } from './views/TeacherSetupView';
import { ClassroomView } from './views/ClassroomView';
import { PastConversationsModal } from './components/PastConversationsModal';
import { ToastContainer } from './components/ToastContainer';
import styles from './App.module.css';
import './styles/index.css';

const ACTIVE_SESSION_STORAGE_KEY = 'student_ai_active_session_id';

export default function App() {
  const [classrooms, setClassrooms] = useState<ClassroomDetail[]>([]);
  const [activeSession, setActiveSession] = useState<SessionData | null>(null);
  const [isLoading, setIsLoading] = useState<boolean>(true);
  const [showPastConversations, setShowPastConversations] = useState<boolean>(false);
  const [endLessonSignal, setEndLessonSignal] = useState<number>(0);
  const [isEndingSession, setIsEndingSession] = useState<boolean>(false);
  const [error, setError] = useState<string | null>(null);
  const [theme, setTheme] = useState<'light' | 'dark'>(() => {
    return (localStorage.getItem('student_ai_theme') as 'light' | 'dark') || 'dark';
  });

  useEffect(() => {
    document.documentElement.setAttribute('data-theme', theme);
    localStorage.setItem('student_ai_theme', theme);
  }, [theme]);

  const toggleTheme = () => {
    setTheme((prev) => (prev === 'dark' ? 'light' : 'dark'));
  };

  useEffect(() => {
    let isMounted = true;
    const savedSessionId = sessionStorage.getItem(ACTIVE_SESSION_STORAGE_KEY);

    Promise.all([
      api.getClassrooms(),
      savedSessionId
        ? api.getSession(savedSessionId).catch(() => null)
        : Promise.resolve(null)
    ])
      .then(([data, restoredSession]) => {
        if (!isMounted) return;
        setClassrooms(data);
        if (restoredSession && !restoredSession.endedAt) {
          setEndLessonSignal(0);
          setIsEndingSession(false);
          setActiveSession(restoredSession);
        } else if (savedSessionId) {
          sessionStorage.removeItem(ACTIVE_SESSION_STORAGE_KEY);
        }
        setIsLoading(false);
      })
      .catch((err) => {
        if (isMounted) {
          console.error('Failed to load classrooms:', err);
          setError('Could not connect to the backend server. Please verify backend is running on port 8080.');
          setIsLoading(false);
        }
      });

    return () => { isMounted = false; };
  }, []);

  const clearActiveSessionState = () => {
    sessionStorage.removeItem(ACTIVE_SESSION_STORAGE_KEY);
    setEndLessonSignal(0);
    setIsEndingSession(false);
    setActiveSession(null);
  };

  const handleStartSession = async (
    teacherName: string,
    teacherBadge: TeacherBadge,
    classroomId?: string,
    scenarioId?: string
  ) => {
    if (classrooms.length === 0) {
      throw new Error('No classrooms available to start a session.');
    }

    const targetClassroom = (classroomId ? classrooms.find((c) => c.id === classroomId) : null) || classrooms[0];
    const targetScenario = (scenarioId ? targetClassroom.scenarios?.find((s) => s.id === scenarioId) : null) || targetClassroom.scenarios?.[0];

    if (!targetScenario) {
      throw new Error('No scenario configured in this classroom.');
    }

    const session = await api.createSession({
      teacherName,
      teacherBadge,
      classroomId: targetClassroom.id,
      scenarioId: targetScenario.id,
      studentIds: targetClassroom.students?.map((s) => s.id)
    });

    sessionStorage.setItem(ACTIVE_SESSION_STORAGE_KEY, session.id);
    setEndLessonSignal(0);
    setIsEndingSession(false);
    setActiveSession(session);
  };

  const handleRestart = () => {
    clearActiveSessionState();
  };

  const handleGoHome = () => {
    if (activeSession) {
      if (window.confirm('Do you want to leave the active classroom session and return to the Home page?')) {
        clearActiveSessionState();
      }
    } else {
      clearActiveSessionState();
    }
  };

  const activeClassroom = classrooms[0];

  return (
    <div className="app-viewport">
      <Navbar
        classroomName={activeSession?.classroomName}
        teacherName={activeSession?.teacherName}
        teacherBadge={activeSession?.teacherBadge}
        turnCount={activeSession?.turnCount}
        isEndingSession={isEndingSession}
        onEndSession={activeSession && !isEndingSession ? () => setEndLessonSignal((s) => s + 1) : undefined}
        onOpenPastConversations={() => setShowPastConversations(true)}
        onGoHome={handleGoHome}
        theme={theme}
        onToggleTheme={toggleTheme}
      />

      {error ? (
        <div className={styles.errorContainer}>
          <div className={styles.errorIcon}>⚠️</div>
          <h2 className={styles.errorTitle}>Connection Error</h2>
          <p className={styles.errorMessage}>
            {error}
          </p>
          <button
            type="button"
            className={`btn-primary ${styles.retryButton}`}
            onClick={() => window.location.reload()}
          >
            Retry Connection
          </button>
        </div>
      ) : isLoading ? (
        <div className={styles.loadingContainer}>
          <div className={styles.loadingIcon}>🔬</div>
          <h3 className={styles.loadingTitle}>Loading Classroom Lab...</h3>
          <p className={styles.loadingSubtitle}>
            Initializing curriculum and student models
          </p>
        </div>
      ) : !activeSession && classrooms.length > 0 ? (
        <TeacherSetupView
          classrooms={classrooms}
          classroom={activeClassroom}
          onStartSession={handleStartSession}
          isLoading={isLoading}
        />
      ) : activeSession ? (
        <ClassroomView
          key={activeSession.id}
          session={activeSession}
          onSessionEnded={clearActiveSessionState}
          onRestart={handleRestart}
          endLessonSignal={endLessonSignal}
          isEndingSession={isEndingSession}
          onEndingChange={setIsEndingSession}
          onSessionUpdated={(updated) => {
            if (updated.endedAt) {
              sessionStorage.removeItem(ACTIVE_SESSION_STORAGE_KEY);
            }
            setActiveSession(updated);
          }}
        />
      ) : null}

      {showPastConversations && (
        <PastConversationsModal
          classrooms={classrooms}
          onClose={() => setShowPastConversations(false)}
        />
      )}

      <ToastContainer />
    </div>
  );
}
