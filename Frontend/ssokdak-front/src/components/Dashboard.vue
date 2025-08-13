<template>
  <div class="dashboard-page">
    <!-- 로그인하지 않은 경우 접근 제한 -->
    <div v-if="!isLoggedIn" class="access-denied">
      <div class="access-denied-content">
        <h2>로그인이 필요합니다</h2>
        <p>Dashboard에 접근하려면 먼저 로그인해주세요.</p>
        <button @click="goToLogin" class="login-btn">로그인하기</button>
      </div>
    </div>

    <!-- 로그인한 경우 Dashboard 표시 -->
    <template v-else>
      <!-- Header Component -->
      <Header 
          :isLoggedIn="isLoggedIn" 
          :userName="userName" 
          @navigateToPage="handlePageNavigation"
          @logout="handleLogout"
      />

      <!-- Main Container -->
      <div class="main-container">
        <!-- Information Section -->
        <div class="info-section">
          <div class="info-card">
            <h2>Information</h2>
            <div class="profile-info">
              <div class="profile-image">
                <img 
                  :src="childInfo.profileImage" 
                  :alt="childInfo.name" 
                  @error="handleImageError"
                  @load="handleImageLoad"
                />
              </div>
              <div class="profile-details">
                <h3>{{ childInfo.name }}</h3>
                <p>인형 이름: {{ childInfo.toyType }}</p>
                <p>감지어: {{ childInfo.category }}</p>
              </div>
            </div>
          </div>

          <!-- Calendar Section -->
          <div class="calendar-section">
            <h2>Calendar</h2>
            <div class="calendar-container">
              <div class="calendar-header">
                <button @click="previousMonth">‹</button>
                <span>{{ currentMonthYear }}</span>
                <button @click="nextMonth">›</button>
              </div>
              <div class="calendar-grid">
                <div class="day-header" v-for="day in ['일', '월', '화', '수', '목', '금', '토']" :key="day">
                  {{ day }}
                </div>
                <div 
                  class="calendar-day" 
                  v-for="day in calendarDays" 
                  :key="day.date"
                  :class="{ 
                    'selected': day.isSelected, 
                    'has-record': day.hasRecord,
                    'other-month': !day.isCurrentMonth
                  }"
                  @click="selectDate(day)"
                  :aria-busy="isInitialLoading ? 'true' : 'false'"
                >
                  {{ day.day }}
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- Daily Record Section -->
        <div class="daily-record-section">
          <h2>Daily Record</h2>
          <div class="date-navigation">
            <button @click="previousDay">‹</button>
            <span v-if="formattedSelectedDate">{{ formattedSelectedDate }}</span>
            <span v-else>로딩 중…</span>
            <button @click="nextDay">›</button>
          </div>
          <div class="record-list">
             <div v-if="dailyRecords.length === 0" class="no-records">
               <p>녹음 목록이 없습니다.</p>
             </div>
            <div 
               v-else
              class="record-item" 
               v-for="record in visibleRecords" 
              :key="record.id"
            >
            <div class="record-content">
                <div class="record-time">{{ record.time }}</div>
                <button class="record-play-btn" @click="playRecording(record)">
                  <img src="/images/record.png" alt="재생" />
                </button>
                <div class="record-text">
                  <p>{{ getRecordText(record) }}</p>
                </div>
                </div>
              </div>
             <div v-if="visibleRecords.length < dailyRecords.length" style="text-align:center; margin-top:8px;">
               <button @click="dailyRecordsPage++" style="border:none; background:#e9ecef; border-radius:6px; padding:6px 12px; cursor:pointer;">더 보기</button>
            </div>
          </div>
        </div>

        <!-- Report and Emotion Section -->
        <div class="report-emotion-container">
          <!-- Daily Report Section -->
          <div class="daily-report-section">
            <h2>Daily Report</h2>
            
            <!-- 오늘의 하이라이트 -->
            <div class="report-item">
              <div class="report-header">
                <div class="report-icon">⭐</div>
                <h3>오늘의 하이라이트</h3>
              </div>
              <div class="report-content">
                <p>{{ dailyReport.highlight }}</p>
              </div>
            </div>

            <!-- 대화 패턴 분석 -->
            <div class="report-item">
              <div class="report-header">
                <div class="report-icon">💬</div>
                <h3>대화 패턴 분석</h3>
              </div>
              <div class="report-content">
                <p>{{ dailyReport.pattern }}</p>
              </div>
            </div>

            <div class="report-item">
              <div class="report-header">
                <div class="report-icon">💡</div>
                <h3>추천 육아 방향</h3>
              </div>
              <div class="report-content">
                <ul v-if="Array.isArray(latestRecommendations)" class="recommend-list">
                  <li v-for="(rec, idx) in latestRecommendations" :key="idx">{{ rec }}</li>
                </ul>
                <p v-else>{{ dailyReport.recommendations }}</p>
              </div>
            </div>
          </div>

                   <!-- Emotion Status Section -->
           <div class="emotion-status-section">
             <h2>Emotion Status</h2>

             <div class="emotion-chart-wrapper">
              <div class="emotion-chart">
                <canvas ref="emotionChart" width="200" height="200"></canvas>
              </div>
              <div class="emotion-legend">
                <div class="legend-item" v-for="(value, emotion) in emotionData" :key="emotion">
                  <div class="legend-color" :style="{ backgroundColor: getEmotionColor(emotion) }"></div>
                  <div class="legend-text">
                    <span class="emotion-name">{{ getEmotionName(emotion) }}</span>
                    <span class="emotion-percent">{{ Math.round((value / getTotalEmotion()) * 100) }}%</span>
                  </div>
                </div>
              </div>
             </div>
           </div>
        </div>
      </div>
    </template>
  </div>

  <!-- Toast Component -->
  <Toast 
    v-if="toast.show" 
    :message="toast.message" 
    :type="toast.type" 
    :duration="toast.duration"
  />


</template>

<script>
import { ref, onMounted } from 'vue';
import api from '../api/index.js';
import Header from './Header.vue';
import Toast from './Toast.vue';
import { getUserInfo, getChildDetail, getDetectWords, getChildProfileImage, getChildReport, getLatestChildReport, getChildReportDates } from '../api/user.js';
 

export default {
  name: 'Dashboard',
  components: {
    Header,
    Toast
  },
  props: {
    isLoggedIn: {
      type: Boolean,
      required: true
    }
  },
  emits: ['logout', 'navigate-to-page'],
  data() {
    return {
      userName: '',
      // 아기 정보
      childInfo: {
        name: '',
        profileImage: '',
        toyType: '',
        category: ''
      },
      
      // 현재 날짜 정보
      currentDate: new Date(),
      selectedDate: null, // 초기에는 선택 안 함 → 초기 API 로딩 후 설정
      
      // 일일 기록
      dailyRecords: [],         //  { id, time, detectedKeyword }
      
      // 일일 리포트   {highlight, pattern, recommendations}
      dailyReport: {
        highlight: '',
        pattern: '',
        recommendations: ''
      },
      // 현재 재생 중인 오디오 핸들 (직결 방식 토글 제어)
      currentAudio: null,
      currentAudioRecordId: null,
      // UI 표현용 파생 데이터 (배열 추천 목록)
      latestRecommendations: null,
      
       // 감정 상태 데이터    {angry, sad, happy, surprised, neutral, anxious}
       emotionData: {},
       
       // 대화 기록이 있는 날짜들
       conversationDates: [],
       conversationDatesSet: new Set(),
       
       // Toast 상태
       toast: {
         show: false,
         message: '',
         type: 'success',
         duration: 2000
       },
       
        // 초기 로딩 상태
        isInitialLoading: true,
       // 일일 녹음 리스트 페이징
       dailyRecordsPage: 1,
       pageSize: 15,
       // 리포트 응답 캐시
       reportCache: new Map(),

    }
  },
  computed: {
    currentMonthYear() {
      const months = ['January', 'February', 'March', 'April', 'May', 'June', 
                     'July', 'August', 'September', 'October', 'November', 'December'];
      return `${months[this.currentDate.getMonth()]} ${this.currentDate.getFullYear()}`;
    },
    calendarDays() {
      const year = this.currentDate.getFullYear();
      const month = this.currentDate.getMonth();
      const firstDay = new Date(year, month, 1);
      const lastDay = new Date(year, month + 1, 0);
      const startDate = new Date(firstDay);
      startDate.setDate(startDate.getDate() - firstDay.getDay());
      
      const days = [];
      for (let i = 0; i < 42; i++) {
        const date = new Date(startDate);
        date.setDate(startDate.getDate() + i);
        const isCurrentMonth = date.getMonth() === month;
        
        const formattedDate = this.formatDateToYYYYMMDD(date);
        days.push({
          date: formattedDate,
          day: date.getDate(),
          isCurrentMonth: isCurrentMonth,
          isSelected: this.selectedDate ? this.formatDateToYYYYMMDD(this.selectedDate) === formattedDate : false,
          hasRecord: isCurrentMonth && this.conversationDatesSet.has(formattedDate) // O(1)
        });
      }
      return days;
    },
    
    formattedSelectedDate() {
       return this.selectedDate ? this.formatDateToYYYYMMDD(this.selectedDate) : '';
    },
    visibleRecords() {
      const end = this.dailyRecordsPage * this.pageSize;
      return this.dailyRecords.slice(0, end);
    }
  },
  
  watch: {
    // recommendations 문자열이 목록일 때의 표현을 위해 파생 데이터를 유지
  },
  async mounted() {
    // 로그인한 경우에만 사용자 정보를 가져옵니다
     try {
       if (!this.isLoggedIn) return;
       const childId = localStorage.getItem('currentChildId');

       // 1) 최소 데이터 우선 수집
       const p1 = this.fetchUserInfo();
       const p2 = childId ? getLatestChildReport(childId) : null;
       const [userInfoRes, latestRes] = await Promise.all([
         p1,
         p2
       ]);

       // latest 처리
       if (latestRes?.data?.date) {
         this.selectedDate = new Date(latestRes.data.date);
       }
       if (latestRes?.data) {
         this.applyReport(latestRes.data);
       }
       this.$nextTick(() => this.drawEmotionChart());

       // 2) 부가 데이터는 병렬 백그라운드
      if (childId) {
         Promise.allSettled([
           this.fetchChildInfo(childId),
           this.fetchConversationDates(childId)
         ]);
       }
     } finally {
       this.isInitialLoading = false;
     }
   },
  
  beforeUnmount() {
    // blob URL 정리 (메모리 누수 방지)
    if (this.childInfo.profileImage && this.childInfo.profileImage.startsWith('blob:')) {
      URL.revokeObjectURL(this.childInfo.profileImage);
    }
    // 오디오 정리
    if (this.currentAudio) {
      try { this.currentAudio.pause(); this.currentAudio.src = ''; } catch (e) {}
      this.currentAudio = null;
      this.currentAudioRecordId = null;
    }
  },
  methods: {
    extractRecommendationsArray(reportText) {
      const parsed = this.parseJsonFromPossiblyFencedString(reportText);
      if (parsed && typeof parsed === 'object' && Array.isArray(parsed.recommendations)) {
        return parsed.recommendations;
      }
      if (Array.isArray(parsed)) return parsed;
      return null;
    },
    parseReportText(reportText) {
      const obj = this.parseJsonFromPossiblyFencedString(reportText);
      if (obj && typeof obj === 'object') {
        const highlight = obj.highlight || '';
        const pattern = obj.pattern || '';
        let recommendations = '';
        if (Array.isArray(obj.recommendations)) {
          recommendations = obj.recommendations.join('\n');
        } else if (typeof obj.recommendations === 'string') {
          recommendations = obj.recommendations;
        }
        return { highlight, pattern, recommendations };
      }
      const fallback = typeof reportText === 'string' ? this.stripMarkdownFences(reportText).trim() : '';
      return { highlight: fallback, pattern: fallback, recommendations: fallback };
    },
    stripMarkdownFences(text) {
      try {
        if (typeof text !== 'string') return '';
        const trimmed = text.trim();
        const fenceMatch = trimmed.match(/^```(?:json|js|javascript)?\s*([\s\S]*?)\s*```$/i);
        if (fenceMatch) return fenceMatch[1] || '';
        return trimmed;
      } catch (_) {
        return '';
      }
    },
    parseJsonFromPossiblyFencedString(text) {
      try {
        if (!text) return null;
        if (typeof text === 'object') return text;
        if (typeof text !== 'string') return null;
        let s = text.trim();
        // ```json ... ``` 형태 제거
        const fence = s.match(/^```(?:json|js|javascript)?\s*([\s\S]*?)\s*```$/i);
        if (fence) s = fence[1].trim();
        // 직접 파싱 시도
        if (s.startsWith('{') || s.startsWith('[')) {
          return JSON.parse(s);
        }
        // 문자열 내 JSON 블록 추출 시도
        const objMatch = s.match(/\{[\s\S]*\}/);
        if (objMatch) {
          return JSON.parse(objMatch[0]);
        }
        const arrMatch = s.match(/\[[\s\S]*\]/);
        if (arrMatch) {
          return JSON.parse(arrMatch[0]);
        }
        return null;
      } catch (_) {
        return null;
      }
    },
    // 사용자 정보 가져오기
    async fetchUserInfo() {
      try {
        const response = await getUserInfo();
        this.userName = response.data.nickname || '사용자';
      } catch (error) {
        console.error('사용자 정보 가져오기 실패:', error);
        this.userName = '사용자';
      }
    },

    // 이미지 에러 핸들러
    handleImageError(event) {
      // 이미지 로드 실패 시 기본 이미지로 대체
      event.target.src = '/images/baby_angel.png';
      console.warn('프로필 이미지 로드 실패, 기본 이미지로 대체:', event.target.src);
    },

    // 이미지 로드 핸들러
    handleImageLoad(event) {
      // 이미지 로드 성공 시 로그 (디버깅용)
      console.log('프로필 이미지 로드 성공:', event.target.src);
    },

    // 아이 정보 가져오기
    async fetchChildInfo(childId) {
      try {
        // 이전 blob URL 정리 (메모리 누수 방지)
        if (this.childInfo.profileImage && this.childInfo.profileImage.startsWith('blob:')) {
          URL.revokeObjectURL(this.childInfo.profileImage);
        }
        
        const response = await getChildDetail(childId);
        const detectWords = await getDetectWords(childId);
        
        // 프로필 이미지를 API로 가져와서 blob URL로 변환
        let profileImageUrl = '/images/baby_angel.png'; // 기본 이미지
        try {
          const imageResponse = await getChildProfileImage(childId);
          profileImageUrl = URL.createObjectURL(imageResponse.data);
        } catch (imageError) {
          console.error(`자녀 ${childId}의 프로필 이미지 로드 실패:`, imageError);
          // 실패 시 기본 이미지 사용
        }
        
        this.childInfo = {
          name: response.data.childName,
          profileImage: profileImageUrl,
          toyType: response.data.wakeWord,
          category: detectWords.data.map(word => word.word).join(' / ')
        }
        console.log("아이 정보:", this.childInfo);

      } catch (error) {
        console.error('아이 정보 가져오기 실패:', error);
      }
    },

    // 일일 리포트 가져오기
    async fetchDailyReport(childId, date) {
      try {
         // date가 null이면 최신 리포트를 가져옴 (Dashboard 진입 시)
         if (!date) {
           const response = await getLatestChildReport(childId);
           const latestReport = response.data;
           if (latestReport?.date) {
             this.selectedDate = new Date(latestReport.date);
           }
           this.applyReport(latestReport);
           return;
         }
        
        // 특정 날짜의 리포트 가져오기
        const response = await getChildReport(childId, date);
        const todayReport = response.data;
        if (todayReport) {
          this.applyReport(todayReport);
        } else {
          this.dailyReport = {
            highlight: "해당 날짜에 데이터가 없습니다.",
            pattern: "해당 날짜에 데이터가 없습니다.",
            recommendations: "해당 날짜에 데이터가 없습니다.",
          };
          this.latestRecommendations = null;
          this.dailyRecords = [];
          this.emotionData = {
            angry: 0,
            sad: 0,
            happy: 0,
            surprised: 0,
            neutral: 0,
            anxious: 0,
          };
        }
      } catch (err) {
        console.error('리포트 가져오기 실패:', err);
        const notFound = err && err.response && err.response.status === 404;
        this.dailyReport = notFound ? {
          highlight: "해당 날짜에 데이터가 없습니다.",
          pattern: "해당 날짜에 데이터가 없습니다.",
          recommendations: "해당 날짜에 데이터가 없습니다.",
        } : {
          highlight: "데이터를 불러올 수 없습니다.",
          pattern: "데이터를 불러올 수 없습니다.",
          recommendations: "데이터를 불러올 수 없습니다.",
        };
        this.latestRecommendations = null;
        this.dailyRecords = [];
        this.emotionData = {
          angry: 0,
          sad: 0,
          happy: 0,
          surprised: 0,
          neutral: 0,
          anxious: 0,
        };
      }
    },

    applyReport(report) {
      if (!report) {
        this.dailyReport = { highlight: '', pattern: '', recommendations: '' };
        this.emotionData = { angry: 0, sad: 0, happy: 0, surprised: 0, neutral: 0, anxious: 0 };
        this.dailyRecords = [];
        this.dailyRecordsPage = 1;
        return;
      }
      const parsed = this.parseReportText(report.reportText);
      this.dailyReport = parsed;
      this.latestRecommendations = this.extractRecommendationsArray(report.reportText);
      this.emotionData = {
        angry: report.angerScore,
        sad: report.sadnessScore,
        happy: report.joyScore,
        surprised: report.surpriseScore,
        neutral: report.neutralScore,
        anxious: report.fearScore,
      };
      const mappedRecords = (report.audioClips || []).map((clip, i) => ({
        id: clip.id || i + 1,
        time: this.computeClipDuration(clip.startTime, clip.endTime),
        detectedKeyword: (clip.detectedWord && clip.detectedWord.trim()) ? clip.detectedWord : "",
        emotion: clip.emotion || "중립",
        audioUrl: this.fixedAudioUrl(clip.audioUrl)
      }));
      const seenUrl = new Set();
      const deduped = [];
      for (const rec of mappedRecords) {
        const url = rec && rec.audioUrl;
        if (url) {
          if (seenUrl.has(url)) continue; // 동일 URL은 첫 번째만 사용
          seenUrl.add(url);
          deduped.push(rec);
        } else {
          deduped.push(rec);
        }
      }
      // key 충돌 방지를 위해 id 재할당
      this.dailyRecords = deduped.map((rec, idx) => ({ ...rec, id: idx + 1 }));
      this.dailyRecordsPage = 1;
    },

    // 대화 기록 날짜 목록 가져오기
    async fetchConversationDates(childId) {
      try {
        const response = await getChildReportDates(childId);
        this.conversationDates = response.data || [];
        this.conversationDatesSet = new Set(this.conversationDates);
        console.log("대화 기록 날짜 목록:", this.conversationDates);
      } catch (err) {
        console.error('대화 기록 날짜 목록 가져오기 실패:', err);
        this.conversationDates = [];
        this.conversationDatesSet = new Set();
      }
    },



    // 로그아웃 이벤트 처리
    handleLogout() {
      this.$emit('logout');
    },

    // 페이지 네비게이션 이벤트 처리
    handlePageNavigation(pageName, payload) {
      console.log('Dashboard에서 네비게이션 요청:', pageName, payload);
      // 부모 컴포넌트로 이벤트를 다시 전달
      this.$emit('navigate-to-page', pageName, payload);
    },

    // 로그인 페이지로 이동
    goToLogin() {
      this.$emit('navigate-to-page', 'login');
    },
    
    formatDateToYYYYMMDD(value) {
      // 허용: Date | string | null/undefined
      if (!value) return '';
      const date = value instanceof Date ? value : new Date(value);
      if (isNaN(date.getTime())) return '';
      const year = date.getFullYear();
      const month = String(date.getMonth() + 1).padStart(2, '0');
      const day = String(date.getDate()).padStart(2, '0');
      return `${year}-${month}-${day}`;
    },
    
    formatTimeFromDate(dateString) {
      try {
        const date = new Date(dateString);
        const hours = String(date.getHours()).padStart(2, '0');
        const minutes = String(date.getMinutes()).padStart(2, '0');
        return `${hours}:${minutes}`;
      } catch (error) {
        console.error('시간 포맷팅 실패:', error);
        return "00:00";
      }
    },
    
    computeClipDuration(startTime, endTime) {
      try {
        if (startTime == null || endTime == null) return '00:00';
        const startSec = Number(startTime);
        const endSec = Number(endTime);
        if (isNaN(startSec) || isNaN(endSec) || endSec < startSec) {
          return '00:00';
        }
        const diffSeconds = Math.floor(endSec - startSec);
        const minutes = Math.floor(diffSeconds / 60);
        const seconds = diffSeconds % 60;
        return `${String(minutes).padStart(2, '0')}:${String(seconds).padStart(2, '0')}`;
      } catch (error) {
        console.error('녹음 시간 계산 실패:', error);
        return '00:00';
      }
    },
    
    getRecordText(record) {
       if (record.detectedKeyword && record.detectedKeyword.trim() !== "") {
      return `감지어 "${record.detectedKeyword}" 이/가 감지된 음성 녹음입니다.`;
       } else {
         return `"${record.emotion}" 감정이 감지된 녹음입니다.`;
       }
     },
    
    buildAudioUrl(pathOrUrl) {
      if (!pathOrUrl) return null;
      // axios 인스턴스의 baseURL 우선 사용 (환경변수 및 배포/개발 모두 대응)
      const base = api?.defaults?.baseURL || import.meta.env.VITE_API_BASE_URL || window.location.origin || 'https://www.ssokdak.site';
      const isAbsolute = /^https?:\/\//i.test(pathOrUrl);
      if (isAbsolute) return pathOrUrl;
      if (pathOrUrl.startsWith('/')) return `${base}${pathOrUrl}`;
      return `${base}/${pathOrUrl}`;
    },

    playRecording(record) {
      try {
        const url = record && record.audioUrl ? record.audioUrl : null;
        if (!url) {
          this.showToast('재생할 오디오 URL이 없습니다.', 'error');
          return;
        }

        // 동일 항목 토글 재생/일시정지
        if (this.currentAudio && this.currentAudioRecordId === record.id) {
          if (!this.currentAudio.paused) {
            this.currentAudio.pause();
          } else {
            this.currentAudio.play().catch(() => this.showToast('오디오 재생에 실패했습니다.', 'error'));
          }
          return;
        }

        // 다른 재생 중 오디오 정리
        if (this.currentAudio) {
          try {
            this.currentAudio.pause();
            this.currentAudio.src = '';
          } catch (e) {}
          this.currentAudio = null;
          this.currentAudioRecordId = null;
        }
        if (this.currentObjectUrl) {
          URL.revokeObjectURL(this.currentObjectUrl);
          this.currentObjectUrl = null;
        }

        const audio = new Audio(url);
        audio.crossOrigin = 'anonymous';
        audio.addEventListener('ended', () => {
          this.currentAudio = null;
          this.currentAudioRecordId = null;
        });
        audio.addEventListener('error', () => {
          console.error('오디오 로드 에러 - URL:', url);
          // URL 직접 재생 실패 시, blob으로 재시도
          this.fetchAudioAsBlob(url)
            .then((blobUrl) => {
              if (!blobUrl) throw new Error('빈 blob');
              const blobAudio = new Audio(blobUrl);
              blobAudio.crossOrigin = 'anonymous';
              blobAudio.addEventListener('ended', () => {
                this.currentAudio = null;
                this.currentAudioRecordId = null;
                if (this.currentObjectUrl) {
                  URL.revokeObjectURL(this.currentObjectUrl);
                  this.currentObjectUrl = null;
                }
              });
              blobAudio.addEventListener('error', () => {
                this.showToast('오디오를 불러오는 중 문제가 발생했습니다.', 'error');
                this.currentAudio = null;
                this.currentAudioRecordId = null;
              });
              blobAudio.play().then(() => {
                this.currentAudio = blobAudio;
                this.currentAudioRecordId = record.id;
              }).catch(() => {
                this.showToast('오디오 재생에 실패했습니다.', 'error');
              });
            })
            .catch(() => {
              this.showToast('오디오를 불러오는 중 문제가 발생했습니다.', 'error');
              this.currentAudio = null;
              this.currentAudioRecordId = null;
            });
        });
        audio.play().then(() => {
          this.currentAudio = audio;
          this.currentAudioRecordId = record.id;
        }).catch(() => {
          this.showToast('오디오 재생에 실패했습니다.', 'error');
        });
      } catch (e) {
        console.error('오디오 재생 오류:', e);
        this.showToast('오디오 재생 중 오류가 발생했습니다.', 'error');
      }
    },

    fixedAudioUrl(pathOrUrl) {
      if (!pathOrUrl) return '';
      const BASE = 'http://i13a103.p.ssafy.io:8080';
      let path = String(pathOrUrl);
      if (/^https?:\/\//i.test(path)) {
        try {
          path = new URL(path).pathname;
        } catch (e) {
          // keep as-is
        }
      }
      if (!path.startsWith('/')) path = '/' + path;
      return BASE + path;
    },

    async fetchAudioAsBlob(url) {
      try {
        const token = localStorage.getItem('accessToken');
        const res = await fetch(url, {
          method: 'GET',
          mode: 'cors',
          headers: token ? { 'Authorization': `Bearer ${token}` } : {}
        });
        if (!res.ok) throw new Error(`HTTP ${res.status}`);
        const blob = await res.blob();
        if (this.currentObjectUrl) {
          URL.revokeObjectURL(this.currentObjectUrl);
          this.currentObjectUrl = null;
        }
        const blobUrl = URL.createObjectURL(blob);
        this.currentObjectUrl = blobUrl;
        return blobUrl;
      } catch (e) {
        console.error('오디오 blob 요청 실패:', e);
        return null;
      }
    },
    

    
    async previousMonth() {
      const newDate = new Date(this.currentDate);
      newDate.setMonth(newDate.getMonth() - 1);
      this.currentDate = newDate;
      
      // 월이 변경되면 대화 기록 날짜들 다시 가져오기
      const childId = localStorage.getItem('currentChildId');
      if (childId) {
        await this.fetchConversationDates(childId);
      }
    },
    
    async nextMonth() {
      const newDate = new Date(this.currentDate);
      newDate.setMonth(newDate.getMonth() + 1);
      this.currentDate = newDate;
      
      // 월이 변경되면 대화 기록 날짜들 다시 가져오기
      const childId = localStorage.getItem('currentChildId');
      if (childId) {
        await this.fetchConversationDates(childId);
      }
    },
    
    async previousDay() {
      if (!this.selectedDate) return;
      const newDate = new Date(this.selectedDate);
      newDate.setDate(newDate.getDate() - 1);
      this.selectedDate = newDate;
      console.log('이전 날짜로 이동:', this.formatDateToYYYYMMDD(this.selectedDate));
      
      // 선택된 날짜의 데이터 가져오기
      const childId = localStorage.getItem('currentChildId');
      if (childId) {
        await this.fetchDailyReport(childId, this.formatDateToYYYYMMDD(this.selectedDate));
        this.drawEmotionChart(); // 감정 차트 다시 그리기
      }
    },
    
    async nextDay() {
      if (!this.selectedDate) return;
      const newDate = new Date(this.selectedDate);
      newDate.setDate(newDate.getDate() + 1);
      this.selectedDate = newDate;
      console.log('다음 날짜로 이동:', this.formatDateToYYYYMMDD(this.selectedDate));
      
      // 선택된 날짜의 데이터 가져오기
      const childId = localStorage.getItem('currentChildId');
      if (childId) {
        await this.fetchDailyReport(childId, this.formatDateToYYYYMMDD(this.selectedDate));
        this.drawEmotionChart(); // 감정 차트 다시 그리기
      }
    },
    
     async selectDate(day) {
       if (!day.isCurrentMonth) return;
       // 먼저 UI에 선택만 반영
        this.selectedDate = new Date(day.date);
       const childId = localStorage.getItem('currentChildId');
       if (!childId) return;
       // 데이터 가져오기 (UI는 선택 유지)
       await this.fetchDailyReport(childId, day.date);
       this.drawEmotionChart();
    },
    
    setTodayDate() {
      this.selectedDate = new Date();
      console.log('오늘 날짜 설정:', this.formatDateToYYYYMMDD(this.selectedDate));
      
      // 강제로 Vue의 반응성 시스템을 트리거
      this.$nextTick(() => {
        console.log('캘린더 days 확인:', this.calendarDays.find(d => d.isSelected));
      });
    },
    
         drawEmotionChart() {
       const canvas = this.$refs.emotionChart;
       if (!canvas) return;
       
       const ctx = canvas.getContext('2d');
       const centerX = canvas.width / 2;
       const centerY = canvas.height / 2;
       const radius = 80;
       
       // 감정 데이터를 각도로 변환
       const total = Object.values(this.emotionData).reduce((a, b) => a + (Number(b) || 0), 0);
       if (!total) {
         ctx.clearRect(0, 0, canvas.width, canvas.height);
         return;
       }
       let currentAngle = -Math.PI / 2;
       
       // 6가지 감정에 대한 색상 정의
       const colors = {
         angry: '#FF6B6B',      // 분노 - 빨간색
         sad: '#4ECDC4',        // 슬픔 - 청록색
         happy: '#FFE66D',      // 기쁨 - 노란색
         surprised: '#FF8E53',  // 놀람 - 주황색
         neutral: '#95A5A6',    // 중립 - 회색
         anxious: '#9B59B6'     // 불안 - 보라색
       };
       
       const emotions = Object.entries(this.emotionData);
       
       emotions.forEach(([emotion, value]) => {
         const sliceAngle = (value / total) * 2 * Math.PI;
         
         // 파이 슬라이스 그리기
         ctx.beginPath();
         ctx.moveTo(centerX, centerY);
         ctx.arc(centerX, centerY, radius, currentAngle, currentAngle + sliceAngle);
         ctx.closePath();
         ctx.fillStyle = colors[emotion];
         ctx.fill();
         
         currentAngle += sliceAngle;
       });
       
       // 중앙 원 그리기 (도넛 차트 효과)
       ctx.beginPath();
       ctx.arc(centerX, centerY, 40, 0, 2 * Math.PI);
       ctx.fillStyle = '#FFFFFF';
       ctx.fill();
     },
     
     getEmotionColor(emotion) {
       const colors = {
         angry: '#FF6B6B',      // 분노 - 빨간색
         sad: '#4ECDC4',        // 슬픔 - 청록색
         happy: '#FFE66D',      // 기쁨 - 노란색
         surprised: '#FF8E53',  // 놀람 - 주황색
         neutral: '#95A5A6',    // 중립 - 회색
         anxious: '#9B59B6'     // 불안 - 보라색
       };
       return colors[emotion] || '#000000';
     },
     
     getEmotionName(emotion) {
       const names = {
         angry: '분노',
         sad: '슬픔',
         happy: '기쁨',
         surprised: '놀람',
         neutral: '중립',
         anxious: '불안'
       };
       return names[emotion] || emotion;
     },
     
     getTotalEmotion() {
       return Object.values(this.emotionData).reduce((a, b) => a + b, 0);
     },
     
     // 토스트 관련 메서드
     showToast(message, type = 'success', duration = 3000) {
       this.toast = {
         show: true,
         message,
         type,
         duration
       }
       
       // Toast가 사라진 후 상태 초기화
       setTimeout(() => {
         this.toast.show = false
       }, duration + 100) // 애니메이션 시간 고려
     },
     

  }
}
</script>

<style scoped>
.dashboard-page {
  height: 100vh;
  width: 100vw;
  background-color: #f5f5f5;
  font-family: 'Pretendard';
  display: flex;
  flex-direction: column;
  overflow-x: hidden;
  overflow-y: auto;
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

/* 접근 제한 스타일 */
.access-denied {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 100vh;
  width: 100vw;
  background-color: #f5f5f5;
}

.access-denied-content {
  text-align: center;
  background: white;
  padding: 60px 40px;
  border-radius: 12px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.1);
  max-width: 400px;
  width: 90%;
}

.access-denied-content h2 {
  font-size: 24px;
  font-weight: 600;
  color: #333;
  margin-bottom: 16px;
}

.access-denied-content p {
  font-size: 16px;
  color: #666;
  margin-bottom: 24px;
  line-height: 1.5;
}

.login-btn {
  background-color: #FF6B35;
  color: white;
  border: none;
  padding: 12px 24px;
  border-radius: 8px;
  font-size: 16px;
  font-weight: 500;
  cursor: pointer;
  transition: background-color 0.2s ease;
}

.login-btn:hover {
  background-color: #E55A2B;
}

.main-container {
  flex: 1;
  padding: 24px;
  padding-top: calc(6vh + 24px); /* 헤더 높이 + 여백 */
  display: grid;
  grid-template-columns: 350px 0.8fr 0.8fr;
  gap: 24px;
  width: 100%;
  max-width: 100vw;
  margin: 0;
  overflow-x: hidden;
  box-sizing: border-box;
}

/* Information Section */
.info-section {
  display: flex;
  flex-direction: column;
  gap: 10px;
  height: 100%;
  overflow: hidden;
}

.info-card {
  background: white;
  border-radius: 12px;
  padding: 15px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  flex-shrink: 0;
}

.info-card h2 {
  font-size: 18px;
  font-weight: 600;
  margin-bottom: 12px;
  color: #333;
}

.profile-info {
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
}

.profile-image {
  width: 70px;
  height: 70px;
  border-radius: 50%;
  overflow: hidden;
  margin-bottom: 10px;
}

.profile-image img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.profile-details h3 {
  font-size: 15px;
  font-weight: 600;
  margin-bottom: 6px;
  color: #333;
}

.profile-details p {
  font-size: 13px;
  color: #666;
  margin: 2px 0;
}

/* Calendar Section */
.calendar-section {
  background: white;
  border-radius: 12px;
  padding: 20px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  flex: 1;
  overflow: hidden;
  display: flex;
  flex-direction: column;
  min-height: 0;
}

.calendar-section h2 {
  font-size: 20px;
  font-weight: 600;
  margin-bottom: 12px;
  color: #333;
}

.calendar-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 15px;
}

.calendar-header button {
  background: none;
  border: none;
  font-size: 16px;
  cursor: pointer;
  color: #666;
}

.calendar-header span {
  font-weight: 600;
  color: #333;
}

.calendar-container {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-height: 0;
}

.calendar-grid {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  grid-template-rows: auto repeat(6, 1fr);
  gap: 3px;
  flex: 1;
  min-height: 0;
  margin-bottom: 10px;
}

.day-header {
  text-align: center;
  font-size: 12px;
  font-weight: 600;
  color: #666;
  padding: 4px 0;
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 24px;
}

.calendar-day {
  text-align: center;
  padding: 4px;
  font-size: 13px;
  cursor: pointer;
  border-radius: 4px;
  transition: background-color 0.2s;
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 28px;
  aspect-ratio: 1;
}

.calendar-day:hover {
  background-color: #f0f0f0;
  transform: scale(0.9);
  transition: transform 0.2s ease, background-color 0.2s ease;
}

.calendar-day.selected {
  background-color: #4A90E2;
  color: white;
}

.calendar-day.has-record {
  background-color: transparent;
  color: #1976D2;
  position: relative;
  z-index: 1;
}

.calendar-day.selected.has-record {
  background-color: #4A90E2;
  color: white;
}

.calendar-day.has-record::before {
  content: '';
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  width: 28px;
  height: 28px;
  background-color: #BBDEFB;
  border-radius: 50%;
  z-index: -2;
}

.calendar-day.selected.has-record::before {
  display: none; /* 선택된 상태에서는 ::before 숨김 */
}

.calendar-day.other-month {
  color: #ccc;
  cursor: default;
}

.calendar-day.other-month:hover {
  background-color: transparent;
}

/* Daily Record Section */
.daily-record-section {
  background: white;
  border-radius: 12px;
  padding: 20px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  height: 100%;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.daily-record-section h2 {
  font-size: 20px;
  font-weight: 600;
  margin-bottom: 12px;
  color: #333;
}

.date-navigation {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  padding: 10px 0;
}

.date-navigation button {
  background: none;
  border: none;
  font-size: 16px;
  cursor: pointer;
  color: #666;
}

.date-navigation span {
  font-weight: 600;
  color: #333;
}

.record-list {
  display: flex;
  flex-direction: column;
  gap: 15px;
  flex: 1;
  overflow-y: auto;
}
 
 .no-records {
   display: flex;
   align-items: center;
   justify-content: center;
   height: 100%;
   min-height: 200px;
 }
 
 .no-records p {
   color: #999;
   font-size: 14px;
   text-align: center;
   margin: 0;
 }

.record-item {
  display: flex;
  gap: 15px;
  align-items: flex-start;
}

.record-time {
  font-size: 14px;
  color: #666;
  font-weight: 500;
  min-width: 50px;
}

.record-content {
  display: flex;
  align-items: center;
  gap: 10px;
  flex: 1;
  background: #f8f9fa;
  padding: 12px;
  border-radius: 8px;
}

.record-play-btn {
  background: none;
  border: none;
  cursor: pointer;
  padding: 4px;
  border-radius: 4px;
  transition: background-color 0.2s ease;
  display: flex;
  align-items: center;
  justify-content: center;
}

.record-play-btn:hover {
  background-color: #e9ecef;
}

.record-play-btn img {
  width: 24px;
  height: 24px;
  object-fit: contain;
}


.record-text {
  flex: 1;
}

.record-text p {
  margin: 0;
  font-size: 14px;
  color: #333;
}



/* Report and Emotion Container */
.report-emotion-container {
  height: 100%;
  display: flex;
  flex-direction: column;
  gap: 10px;
  overflow: hidden;
  min-height: 0;
}

/* Daily Report Section */
.daily-report-section {
  background: white;
  border-radius: 12px;
  padding: 20px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  height: 52vh;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  min-height: 0;
}

/* Emotion Status Section */
.emotion-status-section {
  background: white;
  border-radius: 12px;
  padding: 20px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  height: 48vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  overflow: hidden;
}

.daily-report-section h2,
.emotion-status-section h2 {
  font-size: 20px;
  font-weight: 600;
  margin-bottom: 12px;
  color: #333;
}

.report-item {
  display: flex;
  flex-direction: column; 
  gap: 4px;
  margin-bottom: 16px;
}

.report-header {
  display: flex;
  align-items: center;
  gap: 8px;
}

.report-icon {
  font-size: 20px;
  width: 30px;
  text-align: center;
}

.report-header h3 {
  font-size: 16px;
  font-weight: 600;
  margin: 0px;
  color: #333;
}

.report-content p {
  padding-left: 40px;
  font-size: 15px;
  line-height: 1.5;
  color: #666;
  margin: 0;
}

/* Recommendations list styling */
.recommend-list {
  padding-left: 40px;
  margin: 0;
  list-style: disc;
}

.recommend-list li {
  font-size: 15px;
  line-height: 1.5;
  color: #666;
  margin-bottom: 6px;
}

.emotion-chart-wrapper {
  display: flex;
  gap: 40px;
  align-items: center;
  justify-content: center;
  flex-wrap: wrap;
  width: 100%;
  height: 100%;
  max-height: calc(100% - 60px); /* 제목 높이 제외 */
}

.emotion-chart {
  display: flex;
  justify-content: center;
  align-items: center;
  flex-shrink: 0;
}

.emotion-legend {
  display: flex;
  flex-direction: column;
  gap: 6px;
  font-size: 11px;
  flex-shrink: 0;
}

.legend-item {
  display: flex;
  align-items: center;
  gap: 6px;
  min-height: 16px;
}

.legend-color {
  width: 10px;
  height: 10px;
  border-radius: 2px;
  flex-shrink: 0;
}

.legend-text {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex: 1;
}

.emotion-name {
  color: #333;
  font-weight: 500;
}

.emotion-percent {
  color: #666;
  font-weight: 600;
  margin-left: 10px;
}

/* Responsive */
@media (max-width: 1200px) {
  .main-container {
    grid-template-columns: 1fr;
    padding: 8px;
    padding-top: calc(6vh + 8px); /* 헤더 높이 + 여백 */
    grid-template-rows: auto auto 1fr;
    gap: 15px;
    max-width: 100vw;
  }
  
  .info-section {
    flex-direction: row;
    height: auto;
    gap: 8px;
  }
  
  .info-card,
  .calendar-section {
    flex: 1;
  }
  
  .report-emotion-container {
    gap: 8px;
  }
}

@media (max-width: 768px) {
  .main-container {
    padding: 6px;
    padding-top: calc(8vh + 6px); /* 중간 화면에서 헤더 높이 조정 */
    gap: 12px;
    max-width: 100vw;
  }
}

@media (max-width: 480px) {
  .main-container {
    padding: 4px;
    padding-top: calc(12vh + 4px); /* 작은 화면에서 헤더 높이 조정 */
    gap: 8px;
    max-width: 100vw;
  }
}


</style>