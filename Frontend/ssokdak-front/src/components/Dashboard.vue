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
      <!-- Header moved to App.vue (fixed at top) -->

      <!-- Main Container -->
      <div class="main-container">
        <!-- Information Section -->
        <div class="info-section">
          <div class="info-card">
            <h2>Information</h2>
            <div class="profile-info">
              <div class="profile-image">
                <img :src="childInfo.profileImage" :alt="childInfo.name" />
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
            <span>{{ formattedSelectedDate }}</span>
            <button @click="nextDay">›</button>
          </div>
          <div class="record-list">
            <div 
              class="record-item" 
              v-for="record in dailyRecords" 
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
                <div class="record-actions">
                  <button class="delete-btn" @click="deleteRecord(record)" title="녹음 기록 삭제">
                    🗑️
                  </button>
                  <button class="download-btn">↓</button>
                </div>
              </div>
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
                <div class="report-icon">💬</div>
                <h3>추천 육아 방향</h3>
              </div>
              <div class="report-content">
                <p>{{ dailyReport.pattern2 }}</p>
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

  <!-- Confirm Modal -->
  <Teleport to="body">
    <div v-if="showConfirmModal" class="confirm-overlay" @click.self="cancelConfirm">
      <div class="confirm-modal-container">
        <!-- 모달 헤더 -->
        <div class="confirm-header">
          <h3 class="confirm-title">{{ confirmModal.title }}</h3>
        </div>
        
        <!-- 모달 내용 -->
        <div class="confirm-body">
          <p class="confirm-message">{{ confirmModal.message }}</p>
        </div>
        
        <!-- 모달 푸터 -->
        <div class="confirm-footer">
          <button @click="cancelConfirm" class="confirm-btn cancel">
            {{ confirmModal.cancelText }}
          </button>
          <button @click="executeConfirm" class="confirm-btn confirm">
            {{ confirmModal.confirmText }}
          </button>
        </div>
      </div>
    </div>
  </Teleport>
</template>

<script>
import { ref, onMounted } from 'vue';
import Header from './Header.vue';
import Toast from './Toast.vue';
import { getUserInfo, getChildDetail, getDetectWords, getChildReport, getLatestChildReport, getChildReportDates } from '../api/user.js';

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
      userName: '사용자',
      // 아기 정보
      childInfo: {
        name: '',
        profileImage: '',
        toyType: '',
        category: ''
      },
      
      // 현재 날짜 정보
      currentDate: new Date(),
      selectedDate: new Date(), // Date 객체로 변경
      
      // 일일 기록
      dailyRecords: [],         //  { id, time, detectedKeyword }
      
      // 일일 리포트   {highlight, pattern, pattern2}
      dailyReport: {
        highlight: '',
        pattern: '',
        pattern2: ''
      },
      
       // 감정 상태 데이터    {angry, sad, happy, surprised, neutral, anxious}
       emotionData: {},
       
       // Toast 상태
       toast: {
         show: false,
         message: '',
         type: 'success',
         duration: 2000
       },
       
       // 확인 모달 관련 데이터
       showConfirmModal: false,
       confirmModal: {
         title: '',
         message: '',
         confirmText: '확인',
         cancelText: '취소',
         onConfirm: null,
         onCancel: null
       }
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
        
        days.push({
          date: this.formatDateToYYYYMMDD(date),
          day: date.getDate(),
          isCurrentMonth: isCurrentMonth,
          isSelected: this.formatDateToYYYYMMDD(this.selectedDate) === this.formatDateToYYYYMMDD(date),
          hasRecord: isCurrentMonth && [1, 3, 5, 7, 11, 16, 20].includes(date.getDate()) // 고정된 날짜에 기록 표시
        });
      }
      return days;
    },
    
    formattedSelectedDate() {
      return this.formatDateToYYYYMMDD(this.selectedDate);
    }
  },
  async mounted() {
    // 로그인한 경우에만 사용자 정보를 가져옵니다
    if (this.isLoggedIn) {
      // 사용자 정보는 즉시 로딩 (await 없이)
      this.fetchUserInfo();
      
      const childId = localStorage.getItem('currentChildId')
      if (childId) {
        await this.fetchChildInfo(childId);
        await this.fetchDailyReport(childId, this.formattedSelectedDate);
      }
    }
    this.drawEmotionChart();
    this.setTodayDate();
  },
  methods: {
    // 사용자 정보 가져오기
    async fetchUserInfo() {
      try {
        // 먼저 로컬스토리지에서 캐시된 사용자 정보 확인
        const cachedUserInfo = localStorage.getItem('userInfo')
        if (cachedUserInfo) {
          try {
            const parsed = JSON.parse(cachedUserInfo)
            if (parsed.nickname) {
              this.userName = parsed.nickname
            }
          } catch (e) {
            // JSON 파싱 실패 시 무시
          }
        }

        const response = await getUserInfo();
        const nickname = response.data.nickname || '사용자';
        this.userName = nickname;

        // 사용자 정보를 로컬스토리지에 캐시
        localStorage.setItem('userInfo', JSON.stringify({
          nickname: nickname,
          email: response.data.email || ''
        }))
      } catch (error) {
        console.error('사용자 정보 가져오기 실패:', error);
        this.userName = '사용자';
      }
    },

    // 아이 정보 가져오기
    async fetchChildInfo(childId) {
      try {
        const response = await getChildDetail(childId);
        const detectWords = await getDetectWords(childId);
        this.childInfo = {
          name: response.data.childName,
          profileImage: response.data.profileImagePath,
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
        const response = await getChildReport(childId, date);
        const todayReport = response.data;
        if (todayReport) {
          this.dailyReport = {
            highlight: todayReport.reportText,
            pattern: todayReport.reportText,
            pattern2: todayReport.reportText,
          };
          this.dailyRecords = todayReport.recordList;
          this.emotionData = {
            angry: todayReport.angerScore,
            sad: todayReport.sadnessScore,
            happy: todayReport.joyScore,
            surprised: todayReport.surpriseScore,
            neutral: todayReport.neutralScore,
            anxious: todayReport.fearScore,
          };
        } else {
          // 최신 리포트 가져오기
          const response = await getLatestChildReport(childId);
          const latestReport = response.data;
          this.dailyReport = {
            highlight: latestReport.reportText,
            pattern: latestReport.reportText,
            pattern2: latestReport.reportText,
          };
          this.dailyRecords = latestReport.recordList;
          this.emotionData = {
            angry: latestReport.angerScore,
            sad: latestReport.sadnessScore,
            happy: latestReport.joyScore,
            surprised: latestReport.surpriseScore,
            neutral: latestReport.neutralScore,
            anxious: latestReport.fearScore,
          };
        }
      } catch (err) {
        console.error('리포트 가져오기 실패:', err);
        this.dailyReport = {
          highlight: "존재하지 않음",
          pattern: "존재하지 않음",
          pattern2: "존재하지 않음",
        };
        this.dailyRecords = [
          {id: 1, time: "12:34", detectedKeyword: "엄마"},
        ];
        this.emotionData = {
          angry: 0.3,
          sad: 0.3,
          happy: 0.15,
          surprised: 0.1,
          neutral: 0.1,
          anxious: 0.05,
        };
      }
    },

    // 리포트 날짜 목록 가져오기
    async fetchChildReportDates(childId) {
      try {
        const response = await getChildReportDates(childId);
        this.calendarDays = response.data.map(date => ({
          date: date,
          day: new Date(date).getDate(),
          isCurrentMonth: new Date(date).getMonth() === this.currentDate.getMonth(),
          isSelected: date === this.formattedSelectedDate,
          hasRecord: this.dailyRecords.some(record => record.date === date)
        }));

        console.log("리포트 날짜 목록:", this.calendarDays);

      } catch (err) {
        console.error('리포트 날짜 목록 가져오기 실패:', err);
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
    
    formatDateToYYYYMMDD(date) {
      const year = date.getFullYear();
      const month = String(date.getMonth() + 1).padStart(2, '0');
      const day = String(date.getDate()).padStart(2, '0');
      return `${year}-${month}-${day}`;
    },
    
    getRecordText(record) {
      return `감지어 "${record.detectedKeyword}"가 감지된 음성 녹음입니다.`;
    },
    
    playRecording(record) {
      console.log('녹음 재생:', record);
      // TODO: 백엔드에서 받은 녹음 파일 재생 로직
      // 예: this.playAudioFile(record.audioUrl);
    },
    
    deleteRecord(record) {
      this.showConfirm(
        '녹음 기록 삭제',
        `${record.time} 녹음 기록을 정말로 삭제하시겠습니까?`,
        () => {
          console.log('녹음 기록 삭제:', record);
          
          // 로컬 데이터에서 제거 (임시)
          const index = this.dailyRecords.findIndex(r => r.id === record.id);
          if (index !== -1) {
            this.dailyRecords.splice(index, 1);
            this.showToast('녹음 기록이 삭제되었습니다.', 'success');
          }
          
          // TODO: 백엔드 API 호출하여 실제 DB에서 삭제
          // this.deleteRecordFromDB(record.id);
        },
        '삭제'
      );
    },
    
    previousMonth() {
      const newDate = new Date(this.currentDate);
      newDate.setMonth(newDate.getMonth() - 1);
      this.currentDate = newDate;
    },
    
    nextMonth() {
      const newDate = new Date(this.currentDate);
      newDate.setMonth(newDate.getMonth() + 1);
      this.currentDate = newDate;
    },
    
    previousDay() {
      const newDate = new Date(this.selectedDate);
      newDate.setDate(newDate.getDate() - 1);
      this.selectedDate = newDate;
      console.log('이전 날짜로 이동:', this.formatDateToYYYYMMDD(this.selectedDate));
    },
    
    nextDay() {
      const newDate = new Date(this.selectedDate);
      newDate.setDate(newDate.getDate() + 1);
      this.selectedDate = newDate;
      console.log('다음 날짜로 이동:', this.formatDateToYYYYMMDD(this.selectedDate));
    },
    
    selectDate(day) {
      if (day.isCurrentMonth) {
        this.selectedDate = new Date(day.date);
        console.log('선택된 날짜:', day.date);
      }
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
       const total = Object.values(this.emotionData).reduce((a, b) => a + b, 0);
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
     
     // 확인 모달 관련 메서드
     showConfirm(title, message, onConfirm, confirmText = '확인', cancelText = '취소') {
       this.confirmModal = {
         title,
         message,
         confirmText,
         cancelText,
         onConfirm,
         onCancel: null
       };
       this.showConfirmModal = true;
     },
     
     executeConfirm() {
       if (this.confirmModal.onConfirm) {
         this.confirmModal.onConfirm();
       }
       this.closeConfirm();
     },
     
     cancelConfirm() {
       if (this.confirmModal.onCancel) {
         this.confirmModal.onCancel();
       }
       this.closeConfirm();
     },
     
     closeConfirm() {
       this.showConfirmModal = false;
       this.confirmModal = {
         title: '',
         message: '',
         confirmText: '확인',
         cancelText: '취소',
         onConfirm: null,
         onCancel: null
       };
     }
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

.record-actions {
  display: flex;
  gap: 8px;
}

.record-actions button {
  width: 30px;
  height: 30px;
  border: none;
  border-radius: 50%;
  background: #e9ecef;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  transition: background-color 0.2s;
}

.record-actions button:hover {
  background: #dee2e6;
}

.delete-btn {
  color: #dc3545;
  font-size: 14px;
}

.delete-btn:hover {
  background: #f8d7da !important;
  color: #721c24;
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
  font-size: 13px;
  line-height: 1.5;
  color: #666;
  margin: 0;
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

/* Confirm Modal Styles */
.confirm-overlay {
  position: fixed;
  top: 0;
  left: 0;
  width: 100vw;
  height: 100vh;
  background-color: rgba(0, 0, 0, 0.5);
  display: flex;
  justify-content: center;
  align-items: center;
  z-index: 10000;
  backdrop-filter: blur(4px);
}

.confirm-modal-container {
  background: #FFFFFF;
  border-radius: 16px;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.3);
  width: 400px;
  max-width: 90vw;
  overflow: hidden;
  font-family: 'Pretendard', -apple-system, BlinkMacSystemFont, sans-serif;
  animation: confirmModalSlide 0.3s ease-out;
}

@keyframes confirmModalSlide {
  from {
    opacity: 0;
    transform: scale(0.9) translateY(-20px);
  }
  to {
    opacity: 1;
    transform: scale(1) translateY(0);
  }
}

.confirm-header {
  padding: 24px 24px 0px 24px;
  text-align: center;
}

.confirm-title {
  font-size: 20px;
  font-weight: 700;
  color: #07294E;
  margin: 0;
  margin-bottom: 8px;
}

.confirm-body {
  padding: 16px 24px 24px 24px;
  text-align: center;
}

.confirm-message {
  font-size: 16px;
  color: #333;
  line-height: 1.5;
  margin: 0;
  word-break: keep-all;
  white-space: pre-line;
}

.confirm-footer {
  background: #F8F9FA;
  padding: 16px 24px;
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  border-top: 1px solid #E5E5E5;
}

.confirm-btn {
  padding: 10px 20px;
  border: none;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s ease;
  font-family: 'Pretendard', -apple-system, BlinkMacSystemFont, sans-serif;
  min-width: 70px;
}

.confirm-btn.cancel {
  background: #E5E5E5;
  color: #666;
}

.confirm-btn.cancel:hover {
  background: #D0D0D0;
  color: #333;
  transform: translateY(-1px);
}

.confirm-btn.confirm {
  background: #E74C3C;
  color: white;
  box-shadow: 0 2px 8px rgba(231, 76, 60, 0.2);
}

.confirm-btn.confirm:hover {
  background: #C0392B;
  transform: translateY(-1px);
  box-shadow: 0 4px 12px rgba(231, 76, 60, 0.3);
}

/* Confirm Modal Responsive */
@media (max-width: 480px) {
  .confirm-modal-container {
    width: 320px;
  }
  
  .confirm-header {
    padding: 20px 20px 0px 20px;
  }
  
  .confirm-title {
    font-size: 18px;
  }
  
  .confirm-body {
    padding: 14px 20px 20px 20px;
  }
  
  .confirm-message {
    font-size: 15px;
  }
  
  .confirm-footer {
    padding: 14px 20px;
    gap: 10px;
  }
  
  .confirm-btn {
    font-size: 13px;
    padding: 8px 16px;
    min-width: 60px;
  }
}
</style>