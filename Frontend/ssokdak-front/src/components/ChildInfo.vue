<template>
  <div class="child-info-page">
    <!-- Header moved to App.vue (fixed at top) -->
    
    <!-- Toast Component -->
    <Toast 
      v-if="toast.show" 
      :message="toast.message" 
      :type="toast.type" 
      :duration="toast.duration"
    />
    
    <!-- Main Content -->
    <div class="main-container">
      <!-- Page Title -->
      <div class="page-title">
        <h1>안녕하세요, {{ userName }} 님!</h1>
        <div class="title-underline"></div>
      </div>
      
      <!-- Loading State: 최초 접근 시에만 전체 로딩 표시 -->
      <div v-if="isInitialLoad && (isLoading || isGateLoading)" class="loading-container">
        <div class="loading-spinner"></div>
        <p>자녀 정보를 불러오는 중...</p>
      </div>
      
      <!-- Content Section - No Children -->
      <div v-else-if="!hasChildInfo" class="content-section">
        <!-- Angel Image -->
        <div class="angel-image-container">
          <img src="/images/baby_angel.png" alt="Baby Angel" class="angel-image" />
        </div>
        
        <!-- Message Text -->
        <div class="message-text">
          아기 천사를 기다리고 있어요
        </div>
        
        <!-- Register Button -->
        <div class="button-container">
          <button class="register-button" @click="handleRegister">
            등록하기
          </button>
        </div>
      </div>

      <!-- Content Section - Has Children -->
      <div v-else class="content-section">
        <div class="children-grid">
          <!-- Existing Children Cards -->
          <div 
            v-for="(child, idx) in paginatedChildren" 
            :key="child.childId" 
            class="child-card"
          >
            <div class="card-header">
              <div class="card-menu" :class="{ active: showCardMenu === child.childId }" @click.stop="toggleCardMenu(child.childId)">
                <span></span>
                <span></span>
                <span></span>
              </div>
              
              <!-- 수정/삭제 메뉴 -->
              <div v-if="showCardMenu === child.childId" class="card-actions" @click.stop>
                <button class="action-btn edit-btn" @click="editChild(child)">수정</button>
                <button class="action-btn delete-btn" @click="deleteChild(child.childId)">삭제</button>
              </div>
            </div>
            
            <div class="card-content" @click="goToDashboard(child.childId)">
              <!-- Child Profile Image -->
              <div class="child-image-container">
                <div v-if="!child.profileImageUrl" class="image-skeleton"></div>
                <img 
                  v-show="!!child.profileImageUrl"
                  :src="child.profileImageUrl" 
                  :alt="child.childName" 
                  class="child-image" 
                  @error="handleImageError"
                  @load="handleImageLoad"
                  loading="eager"
                  fetchpriority="high"
                />
              </div>
              
              <!-- Child Name -->
              <h3 class="child-name">{{ child.childName }}</h3>
              
              <!-- Child Info -->
              <div class="child-info">
                <p class="wake-word">시동어 : {{ child.wakeWord }}</p>
              </div>
            </div>
          </div>

          <!-- Add New Child Card -->
          <div v-if="showAddCard" class="child-card add-card" @click="handleRegister">
            <div class="add-card-content">
              <div class="add-icon">
                <svg width="60" height="60" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
                  <path d="M12 5V19M5 12H19" stroke="#ccc" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
                </svg>
              </div>
              <p class="add-text">추가 등록</p>
            </div>
          </div>
        </div>
        
        <!-- Pagination -->
        <div v-if="totalPages > 1" class="pagination">
          <button 
            class="pagination-btn prev-btn" 
            @click="goToPreviousPage" 
            :disabled="!hasPreviousPage"
            :class="{ disabled: !hasPreviousPage }"
          >
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
              <path d="M15 18L9 12L15 6" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
            </svg>
          </button>
          
          <div class="pagination-info">
            <span class="current-page">{{ currentPage }}</span>
            <span class="separator">/</span>
            <span class="total-pages">{{ totalPages }}</span>
          </div>
          
          <button 
            class="pagination-btn next-btn" 
            @click="goToNextPage" 
            :disabled="!hasNextPage"
            :class="{ disabled: !hasNextPage }"
          >
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
              <path d="M9 18L15 12L9 6" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
            </svg>
          </button>
        </div>
      </div>
    </div>

    <!-- Registration Modal -->
    <Teleport to="body">
      <div v-if="showModal" class="modal-overlay" @click="closeModal">
        <div class="modal-container" @click.stop>
          <!-- Close Button -->
          <button class="modal-close-btn" @click="closeModal">
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
              <path d="M6 6L18 18M6 18L18 6" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
            </svg>
          </button>
          <!-- Left Section - Profile -->
          <div class="modal-left">
            <div class="profile-section">
              <h3 class="profile-title">Profile</h3>
              
              <!-- Profile Image -->
              <div class="profile-image-container">
                <div 
                  class="profile-image" 
                  :class="{ 'disabled': isEditMode }" 
                  @click="!isEditMode && selectProfileImage()"
                  title="아기 프로필 사진 선택"
                >
                  <img v-if="profileImageUrl" :src="profileImageUrl" alt="Profile" />
                  <div v-else class="profile-placeholder">
                    <svg width="40" height="40" viewBox="0 0 24 24" fill="none">
                      <path d="M12 12C14.7614 12 17 9.76142 17 7C17 4.23858 14.7614 2 12 2C9.23858 2 7 4.23858 7 7C7 9.76142 9.23858 12 12 12Z" fill="#ccc"/>
                      <path d="M12 14C7.58172 14 4 17.5817 4 22H20C20 17.5817 16.4183 14 12 14Z" fill="#ccc"/>
                    </svg>
                  </div>
                </div>
              </div>
              <p v-if="isEditMode" class="description" style="text-align:center; margin-top:6px;">
                현재 화면에서는 이미지 변경이 지원되지 않습니다.
              </p>

              <!-- Name Input -->
              <div class="input-group">
                <label>이름</label>
                <input v-model="childInfo.childName" type="text" placeholder="아이 이름을 입력하세요" />
              </div>

              <!-- Age and Gender -->
              <div class="age-gender-container">
                <div class="input-group half">
                  <label>생년월일</label>
                  <div class="custom-date-input" @click="openCalendar">
                    <input 
                      v-model="formattedBirthDate" 
                      type="text" 
                      :placeholder="formattedBirthDate ? '' : '선택'" 
                      readonly
                      class="date-display-input"
                    />
                    <svg class="calendar-icon" width="20" height="20" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
                      <path d="M8 2V6M16 2V6M3 10H21M5 4H19C20.1046 4 21 4.89543 21 6V20C21 21.1046 20.1046 22 19 22H5C3.89543 22 3 21.1046 3 20V6C3 4.89543 3.89543 4 5 4Z" stroke="#666" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
                    </svg>
                  </div>
                </div>
                <div class="input-group half">
                  <label>성별</label>
                  <div class="gender-buttons">
                    <button 
                      :class="['gender-btn', { active: childInfo.gender === 'MALE' }]"
                      @click="childInfo.gender = 'MALE'"
                    >남</button>
                    <button 
                      :class="['gender-btn', { active: childInfo.gender === 'FEMALE' }]"
                      @click="childInfo.gender = 'FEMALE'"
                    >여</button>
                  </div>
                </div>
              </div>

              <!-- Personality -->
              <div class="input-group">
                <label>성향</label>
                <textarea v-model="childInfo.descriptions" placeholder="아이의 성향을 입력하세요"></textarea>
                <p class="description">
                  <!-- 성격: 조용하고 낯가림이 있지만, 익숙한 사람에게는 밝고 따뜻한 면이 있음<br> -->
                  예시) 성격, 특성, 좋아하는 것, 싫어하는 것 등<br>
                  - 특성: 관찰력이 좋고, 말을 천천히 하지만 표현은 정확함.<br>
                  - 좋아하는 것: 꽃, 인형놀이, 색칠하기<br>
                  <!-- 싫어하는 것: 낯선 사람, 여름 -->
                </p>
              </div>
            </div>
          </div>

          <!-- Right Section - Additional Info -->
          <div class="modal-right">
            <div class="info-section">
              <h3 class="section-title">{{ isEditMode ? '아기 정보 수정하기' : '인형 정보 등록' }}</h3>

              <!-- Serial Number -->
              <div class="input-group">
                <div class="title-input-row">
                  <label class="field-title">시리얼 넘버</label>
                  <div class="serial-input-container">
                    <input v-model="deviceInfo.deviceSerialNumber" type="text" placeholder="시리얼 넘버를 입력하세요" />
                    <button class="lookup-btn" @click="verifySerialNumber" :disabled="isVerifying">
                      {{ isVerifying ? '조회 중...' : '조회' }}
                    </button>
                  </div>
                </div>
              </div>

              <!-- Wake Word -->
              <div class="input-group">
                <div class="title-input-row">
                  <label class="field-title">시동어</label>
                  <input v-model="deviceInfo.wakeWord" type="text" placeholder="시동어를 입력하세요" />
                </div>
                <p class="description aligned">아이가 인형에게 말을 걸 때 대화를 시작하도록 유도하는<br>'말 걸기 신호어'를 의미합니다.</p>
              </div>

              <!-- Detection Keywords -->
              <div class="input-group">
                <div class="title-input-row">
                  <label class="field-title">감지어</label>
                  <p class="description inline">감지어는 기본적으로 욕설, 폭력, 우울 등의 카테고리 내에서<br>'쏙닥' 연구팀이 설정한 위험 단어들이 포함되어 있습니다.</p>
                </div>
                
                <div class="keywords-section aligned">
                  <label class="sub-label aligned">추가 감지어 등록</label>
                  <div class="keyword-input-container">
                    <input v-model="newKeyword" type="text" placeholder="" />
                    <button class="add-keyword-btn" @click="addKeyword">등록</button>
                  </div>
                  
                  <!-- Selected Keywords -->
                  <div class="selected-keywords">
                    <span 
                      v-for="(keyword, index) in selectedKeywords" 
                      :key="index" 
                      class="keyword-tag"
                    >
                      {{ keyword.word }}
                      <button @click="removeKeyword(index)" class="remove-btn">×</button>
                    </span>
                  </div>
                </div>

                <p class="keyword-description aligned">
                  감지어는 명사형으로 등록하면,<br>
                  AI가 형태소를 분석해 해당 단어의 다양한 활용형을 모두 감지할 수 있습니다.<br>
                  예) '울음' → '울어', '울었어', '울고' 등
                </p>
              </div>

              <!-- Save Button -->
              <div class="modal-actions">
                <button class="save-button" @click="saveChildInfo" :disabled="isSaving">
                  {{ isSaving ? '저장 중...' : (isEditMode ? '수정' : '저장') }}
                </button>
              </div>
            </div>
          </div>

          <!-- Hidden file input -->
          <input ref="fileInput" type="file" @change="handleFileSelect" accept="image/*" style="display: none" />
        </div>
      </div>
    </Teleport>

    <!-- Custom Calendar Modal -->
    <Teleport to="body">
      <div v-if="showCalendar" class="calendar-overlay" @click.self="closeCalendar">
        <div class="calendar-modal-container">
          <!-- 달력 헤더 -->
          <div class="calendar-header">
            <div class="year-navigation">
              <!-- 년도 네비게이션 -->
              <button @click="prevYear" class="nav-btn year-nav">
                <svg width="16" height="16" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
                  <path d="M11 19l-7-7 7-7m8 14l-7-7 7-7" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" />
                </svg>
              </button>
              <span class="year-display">{{ viewYear }}년</span>
              <button @click="nextYear" class="nav-btn year-nav">
                <svg width="16" height="16" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
                  <path d="M13 5l7 7-7 7M5 5l7 7-7 7" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" />
                </svg>
              </button>
            </div>
            <div class="month-navigation">
              <!-- 월 네비게이션 -->
              <button @click="prevMonth" class="nav-btn month-nav">
                <svg width="16" height="16" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
                  <path d="M15 19l-7-7 7-7" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" />
                </svg>
              </button>
              <span class="month-display">{{ monthNames[viewMonth] }}</span>
              <button @click="nextMonth" class="nav-btn month-nav">
                <svg width="16" height="16" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
                  <path d="M9 5l7 7-7 7" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" />
                </svg>
              </button>
            </div>
          </div>

          <!-- 달력 바디 -->
          <div class="calendar-body">
            <!-- 요일 헤더 -->
            <div class="weekday-header">
              <div v-for="day in weekdayNames" :key="day" class="weekday-cell" :class="{
                'sunday': day === '일',
                'saturday': day === '토'
              }">
                {{ day }}
              </div>
            </div>

            <!-- 날짜 그리드 -->
            <div class="calendar-grid">
              <div
                v-for="(day, index) in calendarDays"
                :key="index"
                @click="selectDate(day)"
                class="date-cell"
                :class="{
                  'other-month': !day.isCurrentMonth,
                  'current-month': day.isCurrentMonth && !day.isSelected && !day.isToday,
                  'today': day.isToday && !day.isSelected,
                  'selected': day.isSelected,
                  'disabled': day.isDisabled
                }"
              >
                {{ day.date.getDate() }}
                <div v-if="day.isToday && !day.isSelected" class="today-indicator"></div>
              </div>
            </div>
          </div>

          <!-- 달력 푸터 -->
          <div class="calendar-footer">
            <button @click="clearDate" class="footer-btn clear-btn">
              초기화
            </button>
            <div class="footer-actions">
              <button @click="closeCalendar" class="footer-btn cancel-btn">
                취소
              </button>
              <button @click="confirmDate" class="footer-btn confirm-btn">
                확인
              </button>
            </div>
          </div>
        </div>
      </div>
    </Teleport>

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

    <!-- Serial Verification Modal -->
    <Teleport to="body">
      <div v-if="showSerialModal" class="serial-overlay" @click.self="closeSerialModal">
        <div class="serial-modal-container">
          <!-- 모달 헤더 -->
          <div class="serial-header">
            <h3 class="serial-title">시리얼 넘버 조회 결과</h3>
            <button @click="closeSerialModal" class="serial-close-btn">
              <svg width="20" height="20" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
                <path d="M6 6L18 18M6 18L18 6" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
              </svg>
            </button>
          </div>
          
          <!-- 모달 내용 -->
          <div class="serial-body">
            <div class="serial-icon" :class="{ success: serialModal.isSuccess, error: !serialModal.isSuccess }">
              <svg v-if="serialModal.isSuccess" width="48" height="48" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
                <path d="M9 12L11 14L15 10M21 12C21 16.9706 16.9706 21 12 21C7.02944 21 3 16.9706 3 12C3 7.02944 7.02944 3 12 3C16.9706 3 21 7.02944 21 12Z" stroke="#22C55E" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
              </svg>
              <svg v-else width="48" height="48" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
                <path d="M12 9V13M12 17H12.01M21 12C21 16.9706 16.9706 21 12 21C7.02944 21 3 16.9706 3 12C3 7.02944 7.02944 3 12 3C16.9706 3 21 7.02944 21 12Z" stroke="#EF4444" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
              </svg>
            </div>
            
            <h4 class="serial-result-title" :class="{ success: serialModal.isSuccess, error: !serialModal.isSuccess }">
              {{ serialModal.isSuccess ? '조회 성공' : '조회 실패' }}
            </h4>
            
            <p class="serial-message">{{ serialModal.message }}</p>
            
            <div v-if="serialModal.serial" class="serial-info">
              <span class="serial-label">시리얼 넘버:</span>
              <span class="serial-value" :class="{ success: serialModal.isSuccess, error: !serialModal.isSuccess }">{{ serialModal.serial }}</span>
            </div>
          </div>
          
          <!-- 모달 푸터 -->
          <div class="serial-footer">
            <button @click="closeSerialModal" class="serial-btn confirm">
              확인
            </button>
          </div>
        </div>
      </div>
    </Teleport>
  </div>
</template>

<script>
import Header from './Header.vue'
import Toast from './Toast.vue'
import { getUserInfo, getChildren, createChild, updateChild, deleteChild as deleteChildApi, addDetectWord, getDetectWords, getChildDetail, getChildDescriptions, getChildProfileImage, deleteDetectWord, verifySerial  } from '../api/user'

export default {
  props: {
    isLoggedIn: {
      type: Boolean,
      default: false
    }
  },
  name: 'ChildInfo',
  components: {
    Header,
    Toast
  },
  data() {
    return {
      // 사용자 정보
      userName: "사용자",

      // 자녀 정보 상태
      hasChildInfo: false,
      childrenList: [],
      isLoading: true,
      
      // 모달 관련 데이터
      showModal: false,
      profileImageUrl: '',
      profileImageFile: null, // 파일은 여기에
      isEditMode: false,
      editingChildId: null,
      showCardMenu: null,
      isSaving: false,
      
      // 아기 정보 폼 데이터
      childInfo: {
        childName: '',
        birth: '',
        gender: '',
        descriptions: ''
      },
      
      // 디바이스 정보 폼 데이터
      deviceInfo: {
        deviceSerialNumber: '',
        wakeWord: ''
      },
      
      // 감지어 관련 데이터
      newKeyword: '',
      selectedKeywords: [],
      detectWordObjects: [],
      
      // 페이지네이션 관련 데이터
      currentPage: 1,
      itemsPerPage: 3,
      // 스냅샷 캐시
      snapshotLoaded: false,
      // 전역 로딩 게이트 상태
      isGateLoading: false,
      gateTargetCount: 0,
      gateLoadedCount: 0,
      gateTimeoutId: null,
      gateMaxWaitMs: 1200,
      // 최초 접근 로딩 여부 (첫 페이지 진입 때만 전체 로딩 표시)
      isInitialLoad: true,
      // 이미지 캐시 (세션 내 재방문/페이지 이동 시 재사용)
      imageCache: {},
      imageCacheOrder: [], // LRU 비슷하게 간단 순서 관리
      
      // Toast 상태
      toast: {
        show: false,
        message: '',
        type: 'success',
        duration: 2000
      },
      
      // 달력 관련 데이터
      showCalendar: false,
      viewYear: new Date().getFullYear(),
      viewMonth: new Date().getMonth(),
      selectedCalendarDate: null,
      tempSelectedDate: null,
      
      // 달력 상수
      monthNames: ['1월', '2월', '3월', '4월', '5월', '6월', '7월', '8월', '9월', '10월', '11월', '12월'],
      weekdayNames: ['일', '월', '화', '수', '목', '금', '토'],
      
      // 확인 모달 관련 데이터
      showConfirmModal: false,
      confirmModal: {
        title: '',
        message: '',
        confirmText: '확인',
        cancelText: '취소',
        onConfirm: null,
        onCancel: null
      },
      
      // 시리얼 조회 모달 관련 데이터
      showSerialModal: false,
      serialModal: {
        isSuccess: false,
        message: '',
        serial: ''
      },
      isVerifying: false
    }
  },
  
  computed: {
    // 현재 페이지에 표시할 아기 리스트
    paginatedChildren() {
      const startIndex = (this.currentPage - 1) * this.itemsPerPage
      const endIndex = startIndex + this.itemsPerPage
      return this.childrenList.slice(startIndex, endIndex)
    },
    // 전체 페이지 수
    totalPages() {
      const basePages = Math.ceil(this.childrenList.length / this.itemsPerPage)
      // 자녀 수가 itemsPerPage의 배수일 때 추가 페이지를 생성하여 "추가 등록" 카드가 항상 보이도록 함
      if (this.childrenList.length > 0 && this.childrenList.length % this.itemsPerPage === 0) {
        return basePages + 1
      }
      return basePages
    },
    // 이전 페이지 버튼 활성화 여부
    hasPreviousPage() {
      return this.currentPage > 1
    },
    // 다음 페이지 버튼 활성화 여부
    hasNextPage() {
      return this.currentPage < this.totalPages
    },
    // 현재 페이지에 "추가 등록" 카드를 표시할지 여부
    showAddCard() {
      return this.currentPage === this.totalPages && this.paginatedChildren.length < this.itemsPerPage
    },
    
    // 달력 관련 computed
    formattedBirthDate() {
      if (!this.childInfo.birth) return '';
      const date = new Date(this.childInfo.birth);
      if (isNaN(date.getTime())) return '';
      const year = String(date.getFullYear()).slice(-2); // 24 (마지막 2자리만)
      const month = String(date.getMonth() + 1).padStart(2, '0');
      const day = String(date.getDate()).padStart(2, '0');
      return `${year}.${month}.${day}`;
    },
    
    calendarDays() {
      const year = this.viewYear;
      const month = this.viewMonth;
      const firstDay = new Date(year, month, 1);
      const lastDay = new Date(year, month + 1, 0);
      const startDate = new Date(firstDay);
      startDate.setDate(startDate.getDate() - firstDay.getDay());
      
      const days = [];
      const today = new Date();
      // 오늘 자정으로 설정하여 정확한 비교
      today.setHours(23, 59, 59, 999);
      
      for (let i = 0; i < 42; i++) {
        const date = new Date(startDate);
        date.setDate(startDate.getDate() + i);
        const isCurrentMonth = date.getMonth() === month;
        const isToday = date.toDateString() === new Date().toDateString();
        const isSelected = this.tempSelectedDate && date.toDateString() === this.tempSelectedDate.toDateString();
        // 미래 날짜는 비활성화
        const isDisabled = date > today;
        
        days.push({
          date: date,
          isCurrentMonth: isCurrentMonth,
          isToday: isToday,
          isSelected: isSelected,
          isDisabled: isDisabled
        });
      }
      return days;
    }
  },
  async mounted() {
    // 클릭 외부 영역에서 메뉴 닫기
    document.addEventListener('click', this.handleClickOutside)

    // 사용자 정보는 즉시 비차단 로드
    this.loadUser()

    // 1) 스냅샷 캐시가 있으면 즉시 렌더(UX 우선)
    try {
      const cached = localStorage.getItem('childrenSnapshot')
      if (cached) {
        const parsed = JSON.parse(cached)
        if (Array.isArray(parsed) && parsed.length >= 0) {
          this.childrenList = parsed
          this.hasChildInfo = this.childrenList.length > 0
          this.snapshotLoaded = true
          // 스냅샷이 붙었으니 보이는 카드의 이미지는 즉시 붙임(캐시 URL이면 바로 표시)
          this.$nextTick(() => this.loadVisibleChildAssets())
        }
      }
    } catch (e) {}

    // 2) 백그라운드 최신화: Children → 보이는 카드 이미지 순으로
    await this.loadChildren()
  },
  beforeUnmount() {
    // 이벤트 리스너 제거
    document.removeEventListener('click', this.handleClickOutside)
  },
  methods: {
    async loadUser() {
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

                const response = await getUserInfo()
                const data = response?.data || {}
                const nickname = data.nickname || data.name || ''
                this.userName = nickname

                // 사용자 정보를 로컬스토리지에 캐시
                localStorage.setItem('userInfo', JSON.stringify({
                    nickname: nickname,
                    email: data.email || ''
                }))
            } catch (error) {
                console.error('사용자 정보 로드 실패:', error)
            }
        },
    // 디버그: FormData 필드/값 출력
    logFormData(formData, label = 'FormData payload') {
      try {
        console.group(label)
        for (const [key, value] of formData.entries()) {
          if (value instanceof File) {
            console.log(`${key}: [File] name=${value.name}, type=${value.type}, size=${value.size} bytes`)
          } else {
            console.log(`${key}:`, value)
          }
        }
        console.groupEnd()
      } catch (e) {
        console.warn('FormData 로깅 중 오류:', e)
      }
    },
    // 안전하게 FormData에 필드 추가
    appendIfPresent(fd, key, value) {
      if (value === undefined || value === null) return 0
      const str = String(value).trim()
      if (str === '') return 0
      fd.append(key, str)
      return 1
    },
    // 자녀 목록 로드
    async loadChildren() {
      try {
        this.isLoading = true
        const response = await getChildren()
        
        this.childrenList = response.data
        this.hasChildInfo = this.childrenList.length > 0
        
        // 현재 페이지에 보이는 자녀 자원 로드
        await this.loadVisibleChildAssets()
        
        // 최신 스냅샷 캐시 저장 (이미지 URL 포함)
        try {
          localStorage.setItem('childrenSnapshot', JSON.stringify(this.childrenList))
        } catch (e) {}
        
      } catch (error) {
        console.error('자녀 목록 로드 실패:', error)
        this.childrenList = []
        this.hasChildInfo = false
      } finally {
        this.isLoading = false
        // 최초 접근 로딩 해제
        this.isInitialLoad = false
      }
    },

    handleClickOutside(event) {
      // 카드 메뉴 외부 클릭 시 메뉴 닫기
      if (!event.target.closest('.card-menu') && !event.target.closest('.card-actions')) {
        this.showCardMenu = null
      }
    },
    handleNavigation(pageIndex) {
      // 비로그인 상태 네비게이션 처리
      console.log('Navigate to page:', pageIndex)
    },
    handlePageNavigation(pageName) {
      // 로그인 상태 페이지 네비게이션 처리
      console.log('ChildInfo에서 네비게이션 요청:', pageName)
      this.$emit('navigateToPage', pageName)
    },
    handleLogin() {
      // 로그인 처리
      console.log('Login clicked')
    },
    handleSignup() {
      // 회원가입 처리
      console.log('Signup clicked')
    },
    handleLogout() {
      // 로그아웃 처리를 부모(App.vue)에게 전달
      this.$emit('logout')
    },
    handleRegister() {
      // 새 아기 등록 버튼 클릭 시 모달 열기
      this.isEditMode = false
      this.editingChildId = null
      this.resetForm()
      this.showModal = true
    },
    goToDashboard(childId) {
      // 아기 카드 클릭 시 대시보드로 이동 (헤더 네비게이션 없음)
      console.log('대시보드로 이동:', childId)
      this.$emit('navigate-to-page', 'dashboard', { childId })
    },
    toggleCardMenu(childId) {
      // 카드 메뉴 토글
      this.showCardMenu = this.showCardMenu === childId ? null : childId
    },
    async editChild(child) {
      this.isEditMode = true
      this.editingChildId = child.childId
      if (this.editingChildId === undefined || this.editingChildId === null) {
        console.warn('[ChildInfo] editChild called with invalid childId:', child.childId)
        this.showToast('잘못된 아기 정보입니다. 다시 시도해주세요.', 'error')
        return
      }

      try {
        // 1. 프로필 이미지, 상세 정보, 감지어, 성향 정보를 모두 병렬로 가져옵니다.
        const [childDetailResponse, detectWordsResponse, descriptionsResponse, profileImageResponse] = await Promise.all([
          getChildDetail(child.childId),
          getDetectWords(child.childId),
          getChildDescriptions(child.childId),
          getChildProfileImage(child.childId)
        ])

        const childDetail = childDetailResponse.data
        const detectWords = detectWordsResponse.data
        const descriptions = descriptionsResponse.data
        
        // 2. Blob 응답을 처리하여 profileImageUrl에 할당합니다.
        if (profileImageResponse?.data) {
          // Blob 데이터를 URL로 변환하여 할당
          const blobUrl = URL.createObjectURL(profileImageResponse.data)
          this.profileImageUrl = blobUrl
        } else {
          this.profileImageUrl = '/images/baby_angel.png' // Blob 데이터가 없을 경우 기본 이미지
        }

        // 3. 기존 정보로 폼 데이터를 채웁니다.
        this.childInfo = {
          childName: childDetail.childName,
          birth: childDetail.birth || '',
          gender: childDetail.gender === 'M' ? 'MALE' : (childDetail.gender === 'F' ? 'FEMALE' : (childDetail.gender || '')),
          descriptions: descriptions.length > 0 ? descriptions[0].content : ''
        }
        this.deviceInfo = {
          deviceSerialNumber: childDetail.deviceSerialNumber || '',
          wakeWord: childDetail.wakeWord
        }
        this.detectWordObjects = Array.isArray(detectWords) ? detectWords : []
        this.selectedKeywords = (Array.isArray(detectWords) ? detectWords : []).map(word => ({
          word: word.word,
          detectWordId: word.detectWordId
        }))

        // 4. 메뉴를 닫고 모달을 엽니다.
        this.showCardMenu = null
        this.showModal = true
      } catch (error) {
        console.error('아기 상세 정보 로드 실패:', error)
        this.showToast('아기 정보를 불러오는데 실패했습니다.', 'error')
        this.showCardMenu = null
      }
    },
    async deleteChild(childId) {
      if (!childId && childId !== 0) {
        this.showToast('잘못된 아기 정보입니다. 다시 시도해주세요.', 'error')
        return
      }

      // 삭제할 아기의 이름 찾기
      const childToDelete = this.childrenList.find(child => child.childId === childId)
      const childName = childToDelete ? childToDelete.childName : '아기'

      this.showConfirm(
        '아기 정보 삭제',
        `'${childName}'의 모든 정보가 영구적으로 삭제됩니다.\n정말로 삭제하시겠습니까?`,
        async () => {
          try {
            await deleteChildApi(childId)
            this.childrenList = this.childrenList.filter(child => child.childId !== childId)
            this.showCardMenu = null

            if (this.childrenList.length === 0) {
              this.hasChildInfo = false
            } else {
              const maxPage = Math.ceil(this.childrenList.length / this.itemsPerPage)
              if (this.currentPage > maxPage) this.currentPage = maxPage
            }
            this.showToast('아기 정보가 삭제되었습니다!', 'success')
          } catch (error) {
            console.error('아기 정보 삭제 실패:', error)
            this.showToast('아기 정보 삭제에 실패했습니다.', 'error')
          }
        }
      )
    },
    // 페이지네이션 메서드들
    goToPreviousPage() {
      if (this.hasPreviousPage) {
        this.currentPage--
        // 새 페이지의 자원 로드 (전역 로딩은 최초만)
        this.$nextTick(() => this.loadVisibleChildAssets())
        this.showCardMenu = null // 페이지 변경 시 메뉴 닫기
      }
    },
    goToNextPage() {
      if (this.hasNextPage) {
        this.currentPage++
        // 새 페이지의 자원 로드 (전역 로딩은 최초만)
        this.$nextTick(() => this.loadVisibleChildAssets())
        this.showCardMenu = null // 페이지 변경 시 메뉴 닫기
      }
    },
    goToPage(pageNumber) {
      if (pageNumber >= 1 && pageNumber <= this.totalPages) {
        this.currentPage = pageNumber
        // 지정 페이지의 자원 로드
        this.$nextTick(() => this.loadVisibleChildAssets())
        this.showCardMenu = null
      }
    },
    // cleanupVisibleObjectURLs는 제거하여 이미 로드된 blob URL을 유지 (재로딩 방지)
    async loadVisibleChildAssets() {
      const startIndex = (this.currentPage - 1) * this.itemsPerPage
      const endIndex = Math.min(startIndex + this.itemsPerPage, this.childrenList.length)
      const visibleChildren = this.childrenList.slice(startIndex, endIndex)

      // 전역 게이트: 보이는 카드 수 만큼 목표 설정, 게이트 시작
      this.isGateLoading = true
      this.gateTargetCount = visibleChildren.length
      this.gateLoadedCount = 0
      if (this.gateTimeoutId) clearTimeout(this.gateTimeoutId)
      // 최대 대기시간(1.2s) 이후에는 강제 오픈해 체감 지연 방지
      this.gateTimeoutId = setTimeout(() => {
        this.isGateLoading = false
      }, this.gateMaxWaitMs)

      // 1) 이미지 우선 로드 (체감 속도 개선)
      const imagePromises = visibleChildren.map(async (child) => {
        // 캐시에 있으면 즉시 사용
        const cached = this.getCachedImage(child.childId)
        if (cached) {
          child.profileImageUrl = cached
          this.onGateItemLoaded()
          return
        }
        // 이미 로드된 경우는 건너뜀
        if (child.profileImageUrl && !String(child.profileImageUrl).startsWith('blob:') && child.profileImageUrl !== '/images/baby_angel.png') {
          this.onGateItemLoaded()
          return
        }
        try {
          const imageResponse = await getChildProfileImage(child.childId)
          const blobUrl = URL.createObjectURL(imageResponse.data)
          child.profileImageUrl = blobUrl
          this.setCachedImage(child.childId, blobUrl)
          this.onGateItemLoaded()
        } catch (error) {
          child.profileImageUrl = '/images/baby_angel.png'
          this.onGateItemLoaded()
        }
      })

      // 2) 감지어는 카드 목록에서는 사용되지 않으므로 여기서는 로드하지 않음

      await Promise.all(imagePromises)
      // detectWordsPromises는 백그라운드에서 진행됨
      // 다음 페이지 이미지 미리 불러와 UX 개선
      this.prefetchNextPageImages()
    },
    async prefetchNextPageImages() {
      const startIndexNext = this.currentPage * this.itemsPerPage
      if (startIndexNext >= this.childrenList.length) return
      const endIndexNext = Math.min(startIndexNext + this.itemsPerPage, this.childrenList.length)
      const nextChildren = this.childrenList.slice(startIndexNext, endIndexNext)

      const tasks = nextChildren.map(async (child) => {
        // 캐시되어 있거나 이미 URL이 세팅되어 있으면 스킵
        if (this.getCachedImage(child.childId)) return
        if (child.profileImageUrl && child.profileImageUrl !== '/images/baby_angel.png') return
        try {
          const res = await getChildProfileImage(child.childId)
          const url = URL.createObjectURL(res.data)
          this.setCachedImage(child.childId, url)
          // 다음 페이지 진입 시 즉시 보이도록 미리 할당
          child.profileImageUrl = url
        } catch (e) {
          // 실패 시 스킵 (다음 진입에서 기본 이미지 처리됨)
        }
      })
      try { await Promise.all(tasks) } catch (e) {}
    },
    onGateItemLoaded() {
      this.gateLoadedCount += 1
      if (this.gateLoadedCount >= this.gateTargetCount) {
        this.isGateLoading = false
        if (this.gateTimeoutId) {
          clearTimeout(this.gateTimeoutId)
          this.gateTimeoutId = null
        }
      }
    },
    getCachedImage(childId) {
      const key = String(childId)
      const url = this.imageCache[key]
      if (url && typeof url === 'string') {
        // 사용 시 최근 사용으로 갱신
        this.imageCacheOrder = this.imageCacheOrder.filter(k => k !== key)
        this.imageCacheOrder.push(key)
        return url
      }
      return null
    },
    setCachedImage(childId, blobUrl) {
      const key = String(childId)
      this.imageCache[key] = blobUrl
      this.imageCacheOrder = this.imageCacheOrder.filter(k => k !== key)
      this.imageCacheOrder.push(key)
      // 캐시 최대 50개 유지, 초과분은 해제
      const MAX_CACHE = 50
      while (this.imageCacheOrder.length > MAX_CACHE) {
        const evictKey = this.imageCacheOrder.shift()
        const evictUrl = this.imageCache[evictKey]
        if (evictUrl && String(evictUrl).startsWith('blob:')) {
          try { URL.revokeObjectURL(evictUrl) } catch (e) {}
        }
        delete this.imageCache[evictKey]
      }
    },
    closeModal() {
      // 모달 닫기
      this.showModal = false
      
      // Object URL 정리 (메모리 누수 방지)
      if (this.profileImageUrl && this.profileImageUrl.startsWith('blob:')) {
        URL.revokeObjectURL(this.profileImageUrl)
      }
      
      this.resetForm()
    },
    resetForm() {
      // Object URL 정리 (메모리 누수 방지)
      if (this.profileImageUrl && this.profileImageUrl.startsWith('blob:')) {
        URL.revokeObjectURL(this.profileImageUrl)
      }
      
      // 폼 데이터 초기화
      this.childInfo = {
        childName: '',
        birth: '',
        gender: '',
        descriptions: ''
      }
      this.deviceInfo = {
        deviceSerialNumber: '',
        wakeWord: ''
      }
      this.profileImageUrl = ''
      this.profileImageFile = null
      this.newKeyword = ''
      this.selectedKeywords = []
      this.detectWordObjects = []
    },
    selectProfileImage() {
      // 프로필 이미지 선택
      this.$refs.fileInput.click()
    },
    handleFileSelect(event) {
      // 파일 선택 처리
      const file = event.target.files[0]
      if (!file) return
      
      // 등록일 때만 의미 있음 (수정은 무시)
      this.profileImageFile = file
      const reader = new FileReader()
      reader.onload = (e) => {
        this.profileImageUrl = e.target.result
      }
      reader.readAsDataURL(file)
    },
    // childImageUrl 메서드는 더 이상 사용하지 않음 (loadChildren에서 직접 이미지 로드)
    // childImageUrl(child) {
    //   // 자녀 ID가 없으면 기본 이미지 반환
    //   if (!child?.childId) {
    //     // 로컬 이미지 사용 (via.placeholder.com 대신)
    //     return '/images/baby_angel.png'
    //   }

    //   // API 엔드포인트로 프로필 이미지 요청
    //   const baseURL = import.meta.env.VITE_API_BASE_URL?.trim() || window.location.origin
    //   return `${baseURL}/api/children/${child.childId}/profile-image`
    // },
    handleImageError(event) {
      // 이미지 로드 실패 시 기본 이미지로 대체
      event.target.src = '/images/baby_angel.png'
      console.warn('프로필 이미지 로드 실패, 기본 이미지로 대체:', event.target.src)
      const container = event.target?.parentElement
      const sk = container?.querySelector?.('.image-skeleton')
      if (sk) sk.style.display = 'none'
    },
    handleImageLoad(event) {
      // 이미지 로드 완료 시 스켈레톤 제거
      const container = event.target?.parentElement
      const sk = container?.querySelector?.('.image-skeleton')
      if (sk) sk.style.display = 'none'
    },
    async addKeyword() {
      if (!this.newKeyword.trim()) {
        this.showToast('감지어를 입력해주세요.', 'error');
        return;
      }
      
      if (this.selectedKeywords.some(kw => kw.word === this.newKeyword.trim())) {
        this.showToast('이미 등록된 감지어입니다.', 'error');
        return;
      }
      
      // 수정 모드가 아니면 로컬에만 추가 (저장 시 함께 전송)
      if (!this.isEditMode || !this.editingChildId) {
        const newKeyword = {
          word: this.newKeyword.trim(),
          detectWordId: null // 아직 저장되지 않음
        };
        
        this.selectedKeywords.push(newKeyword);
        this.detectWordObjects.push(newKeyword);
        this.newKeyword = '';
        
        console.log('로컬에 감지어 추가됨:', newKeyword);
        return;
      }
      
      // 수정 모드에서만 API 호출
      try {
        console.log('감지어 등록 API 호출:', this.editingChildId, this.newKeyword.trim());
        
        // API 호출
        const response = await addDetectWord(this.editingChildId, this.newKeyword.trim());
        
        console.log('API 응답:', response.data);
        
        // API 응답 데이터(추가된 감지어 객체)를 로컬 배열에 추가
        const addedKeyword = response.data; // 응답이 단일 객체라고 가정
        
        // 응답 구조 확인 및 안전한 접근
        const newKeyword = {
          word: this.newKeyword.trim(), // 사용자가 입력한 키워드를 그대로 사용
          detectWordId: addedKeyword.detectWordId || addedKeyword.id || addedKeyword.detectWordId
        };
        
        console.log('추가할 키워드:', newKeyword);
        
        this.selectedKeywords.push(newKeyword);
        
        // detectWordObjects 배열에도 추가
        this.detectWordObjects.push(addedKeyword);
        
        // 입력 필드 초기화
        this.newKeyword = '';
        
      } catch (error) {
        console.error('감지어 등록 실패:', error);
        let errorMessage = '감지어 등록에 실패했습니다.';
        
        if (error.response?.data?.message) {
          errorMessage = error.response.data.message;
        } else if (error.response?.status === 400) {
          errorMessage = '잘못된 감지어입니다.';
        } else if (error.response?.status === 409) {
          errorMessage = '이미 등록된 감지어입니다.';
        }
        
        this.showToast(errorMessage, 'error');
      }
    },
    async removeKeyword(index) {
      // 관심어 제거
      const keywordToRemove = this.selectedKeywords[index]
      
      // detectWordObjects가 undefined인 경우를 방지
      if (!this.detectWordObjects || !Array.isArray(this.detectWordObjects)) {
        this.detectWordObjects = []
      }
      
      // keywordToRemove가 객체인지 문자열인지 확인
      const keywordWord = typeof keywordToRemove === 'object' ? keywordToRemove.word : keywordToRemove
      
      // detectWordObjects에서 해당 키워드 찾기
      const detectWordObject = this.detectWordObjects.find(obj => obj.word === keywordWord)
      
      if (detectWordObject && detectWordObject.detectWordId) {
        // API 호출이 필요한 경우
        this.showConfirm(
          '감지어 삭제',
          `'${keywordWord}' 감지어를 정말로 삭제하시겠습니까?`,
          async () => {
            try {
              // API 호출하여 감지어 삭제
              await deleteDetectWord(this.editingChildId, detectWordObject.detectWordId)
              
              // 성공 시 로컬 배열에서 제거
              this.selectedKeywords.splice(index, 1)
              this.detectWordObjects = this.detectWordObjects.filter(obj => obj.detectWordId !== detectWordObject.detectWordId)
              this.showToast('감지어가 삭제되었습니다.', 'success')
            } catch (error) {
              console.error('감지어 삭제 실패:', error)
              this.showToast('감지어 삭제에 실패했습니다.', 'error')
            }
          }
        )
      } else {
        // detectWordId가 없는 경우 (새로 추가된 키워드 등) 로컬에서만 제거
        this.showConfirm(
          '감지어 삭제',
          `'${keywordWord}' 감지어를 정말로 삭제하시겠습니까?`,
          () => {
            this.selectedKeywords.splice(index, 1)
            this.detectWordObjects = this.detectWordObjects.filter(obj => obj.word !== keywordWord)
            this.showToast('감지어가 삭제되었습니다.', 'success')
          }
        )
      }
    },
    async saveChildInfo() {
      // 필수 필드 검증
      if (!this.childInfo.childName.trim()) {
        this.showToast('아이 이름을 입력해주세요.', 'error')
        return
      }
      
      if (!this.deviceInfo.wakeWord.trim()) {
        this.showToast('시동어를 입력해주세요.', 'error')
        return
      }
      
      // 아기 정보 저장
      this.isSaving = true
      try {
        if (this.isEditMode && this.editingChildId) {
          // 수정 모드: JSON 형태로 전송 (파일 제외)
          const updateData = {
            childName: this.childInfo.childName.trim(),
            wakeWord: this.deviceInfo.wakeWord.trim()
          }
          
          // 선택 필드만 값 있을 때 추가
          if (this.childInfo.birth) updateData.birth = this.childInfo.birth
          if (this.childInfo.gender) {
            updateData.gender = this.childInfo.gender === 'MALE' ? 'M' : (this.childInfo.gender === 'FEMALE' ? 'F' : this.childInfo.gender)
          }
          if (this.deviceInfo.deviceSerialNumber && this.deviceInfo.deviceSerialNumber.trim()) {
            updateData.deviceSerialNumber = this.deviceInfo.deviceSerialNumber.trim()
          }
          if (this.childInfo.descriptions && String(this.childInfo.descriptions).trim()) {
            // descriptions는 배열 형태로 전송
            updateData.descriptions = [String(this.childInfo.descriptions).trim()]
          }
          

          
          await updateChild(this.editingChildId, updateData)
          
          // 전체 재로딩 대신 로컬 상태만 업데이트
          const childIndex = this.childrenList.findIndex(child => child.childId === this.editingChildId)
          if (childIndex !== -1) {
            this.childrenList[childIndex].childName = updateData.childName
            this.childrenList[childIndex].wakeWord = updateData.wakeWord
            if (updateData.birth) this.childrenList[childIndex].birth = updateData.birth
            if (updateData.gender) this.childrenList[childIndex].gender = updateData.gender
            if (updateData.deviceSerialNumber) this.childrenList[childIndex].deviceSerialNumber = updateData.deviceSerialNumber
          }
          
          this.showToast('아기 정보가 수정되었습니다!', 'success')
          
        } else {
          // 등록 모드: 서버가 @ModelAttribute를 사용하므로 항상 multipart/form-data 로 전송
          if (true) {
            // 파일이 있는 경우: FormData 사용
            const fd = new FormData()
            
            // 필수 필드 (백엔드 바인딩 호환을 위해 snake_case도 함께 추가)
            fd.append('childName', this.childInfo.childName.trim())
            fd.append('child_name', this.childInfo.childName.trim())
            fd.append('wakeWord', this.deviceInfo.wakeWord.trim())
            
            // 선택 필드
            if (this.childInfo.birth) fd.append('birth', this.childInfo.birth)
            if (this.childInfo.gender) {
              const genderCode = this.childInfo.gender === 'MALE' ? 'M' : (this.childInfo.gender === 'FEMALE' ? 'F' : this.childInfo.gender)
              fd.append('gender', genderCode)
            }
            if (this.deviceInfo.deviceSerialNumber && this.deviceInfo.deviceSerialNumber.trim()) {
              fd.append('deviceSerialNumber', this.deviceInfo.deviceSerialNumber.trim())
            }
            if (this.childInfo.descriptions && String(this.childInfo.descriptions).trim()) {
              fd.append('descriptions', String(this.childInfo.descriptions).trim())
            }
            
            // 파일 유효성 검사 및 추가(있을 때만)
            if (this.profileImageFile) {
              const allowed = ['image/jpeg', 'image/png', 'image/webp']
              if (!allowed.includes(this.profileImageFile.type)) {
                this.showToast('이미지는 JPG, PNG, WEBP 형식만 업로드 가능합니다.', 'error')
                return
              }
              if (this.profileImageFile.size > 5 * 1024 * 1024) {
                this.showToast('이미지 크기는 5MB 이하만 업로드 가능합니다.', 'error')
                return
              }
              fd.append('file', this.profileImageFile)
            }
            
            this.logFormData(fd, 'POST /api/children FormData payload')
            const res = await createChild(fd)
            const newChildId = res?.data?.childId || res?.data?.id
            
            // 등록 후 감지어 추가
            if (newChildId && Array.isArray(this.selectedKeywords) && this.selectedKeywords.length > 0) {
              for (const kw of this.selectedKeywords) {
                const word = typeof kw === 'string' ? kw : kw?.word
                if (word && String(word).trim()) {
                  try { 
                    await addDetectWord(newChildId, String(word).trim()) 
                  } catch (e) { 
                    console.error('감지어 추가 실패:', word, e) 
                  }
                }
              }
            }
          }
          
          await this.loadChildren()
          this.hasChildInfo = true
          this.showToast('아기 정보가 저장되었습니다!', 'success')
        }
        
        this.closeModal()
        
      } catch (error) {
        console.error('아기 정보 저장 실패:', error)
        console.error('에러 응답:', error.response?.data)
        console.error('에러 상태:', error.response?.status)
        
        let errorMessage = '아기 정보 저장에 실패했습니다.'
        
        if (error.response?.data?.message) {
          errorMessage = error.response.data.message
        } else if (error.response?.status === 400) {
          errorMessage = '입력 정보를 확인해주세요.'
        } else if (error.response?.status === 409) {
          errorMessage = '이미 등록된 시동어입니다.'
        } else if (error.response?.status === 500) {
          errorMessage = '서버 오류가 발생했습니다. 잠시 후 다시 시도해주세요.'
        }
        
        this.showToast(errorMessage, 'error')
      } finally {
        this.isSaving = false
      }
    },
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
    
    // 달력 관련 메서드
    openCalendar() {
      this.showCalendar = true;
      
      // 기존 생년월일이 있으면 그 날짜로 초기화
      if (this.childInfo.birth) {
        const existingDate = new Date(this.childInfo.birth);
        if (!isNaN(existingDate.getTime())) {
          this.tempSelectedDate = new Date(existingDate);
          this.viewYear = existingDate.getFullYear();
          this.viewMonth = existingDate.getMonth();
        }
      } else {
        this.tempSelectedDate = null;
        const today = new Date();
        this.viewYear = today.getFullYear();
        this.viewMonth = today.getMonth();
      }
    },
    
    closeCalendar() {
      this.showCalendar = false;
      this.tempSelectedDate = null;
    },
    
    prevYear() {
      this.viewYear--;
    },
    
    nextYear() {
      this.viewYear++;
    },
    
    prevMonth() {
      if (this.viewMonth === 0) {
        this.viewMonth = 11;
        this.viewYear--;
      } else {
        this.viewMonth--;
      }
    },
    
    nextMonth() {
      if (this.viewMonth === 11) {
        this.viewMonth = 0;
        this.viewYear++;
      } else {
        this.viewMonth++;
      }
    },
    
    selectDate(day) {
      if (!day.isDisabled) {
        this.tempSelectedDate = new Date(day.date);
      }
    },
    
    confirmDate() {
      if (this.tempSelectedDate) {
        // YYYY-MM-DD 형식으로 변환하여 저장
        const year = this.tempSelectedDate.getFullYear();
        const month = String(this.tempSelectedDate.getMonth() + 1).padStart(2, '0');
        const date = String(this.tempSelectedDate.getDate()).padStart(2, '0');
        this.childInfo.birth = `${year}-${month}-${date}`;
      }
      this.closeCalendar();
    },
    
    clearDate() {
      this.tempSelectedDate = null;
      this.childInfo.birth = '';
      this.closeCalendar();
    },
    
    // 확인 모달 관련 메서드
    showConfirm(title, message, onConfirm, confirmText = '삭제', cancelText = '취소') {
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
        confirmText: '취소',
        onConfirm: null,
        onCancel: null
      };
    },
    
    // 시리얼 넘버 조회 메서드
    async verifySerialNumber() {
      const serialNumber = this.deviceInfo.deviceSerialNumber?.trim();
      
      if (!serialNumber) {
        this.showToast('시리얼 넘버를 입력해주세요.', 'error');
        return;
      }
      
      this.isVerifying = true;
      
      try {
        const response = await verifySerial(serialNumber);
        const data = response.data;
        
        this.serialModal = {
          isSuccess: data.ok,
          message: data.message,
          serial: data.serial || serialNumber
        };
        
        this.showSerialModal = true;
        
      } catch (error) {
        console.error('시리얼 넘버 조회 실패:', error);
        
        // 404나 400 에러의 경우 등록되지 않은 시리얼로 처리
        if (error.response?.status === 404 || error.response?.status === 400) {
          this.serialModal = {
            isSuccess: false,
            message: '등록되지 않은 시리얼입니다.',
            serial: null
          };
          this.showSerialModal = true;
        } else {
          this.showToast('시리얼 넘버 조회 중 오류가 발생했습니다.', 'error');
        }
      } finally {
        this.isVerifying = false;
      }
    },
    
    // 시리얼 조회 모달 닫기
    closeSerialModal() {
      this.showSerialModal = false;
      this.serialModal = {
        isSuccess: false,
        message: '',
        serial: ''
      };
    }
  }
}
</script>

<style scoped>
/* Page Container */
.child-info-page {
  width: 100vw;
  min-height: 100vh;
  background-color: #FEF7F5;
  font-family: 'Pretendard';
  position: fixed;
  top: 0;
  left: 0;
  overflow-y: auto;
}

/* Main Container */
.main-container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 100px 20px 40px 20px;
  display: flex;
  flex-direction: column;
  align-items: center;
  min-height: calc(100vh - 100px);
  justify-content: flex-start;
}

/* Page Title */
.page-title {
  text-align: center;
  margin-bottom: 40px;
}

.page-title h1 {
  font-size: 32px;
  font-weight: 700;
  color: #07294E;
  margin: 0 0 8px 0;
  line-height: 1.2;
}

.title-underline {
  width: 300px;
  height: 2px;
  background-color: #07294E;
  margin: 0 auto;
}

/* Content Section */
.content-section {
  background-color: #FFFEF5;
  border-radius: 24px;
  padding: 40px 60px 16px 60px;
  box-shadow: 0 8px 32px rgba(7, 41, 78, 0.08);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: flex-start;
  max-width: 1780px;
  width: 100%;
  min-height: 480px;
  margin: 0 auto;
}

/* Content Section with Children Grid */
.content-section .children-grid {
  max-width: none;
  width: 100%;
  margin: 0;
}

/* Pagination Styles */
.pagination {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 20px;
  margin-top: 20px;
  padding: 10px 0 5px 0;
}

.pagination-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  background: none;
  color: #07294E;
  border: none;
  border-radius: 50%;
  cursor: pointer;
  transition: all 0.3s ease;
  padding: 0;
}

.pagination-btn:hover:not(.disabled) {
  background-color: rgba(7, 41, 78, 0.1);
  transform: scale(1.1);
  color: #0a3558;
}

.pagination-btn.disabled {
  color: #ccc;
  cursor: not-allowed;
  transform: none;
}

.pagination-info {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  font-weight: 500;
  color: #07294E;
  min-width: 60px;
  justify-content: center;
}

.current-page {
  font-size: 16px;
  color: #07294E;
}

.separator {
  color: #999;
  font-weight: 400;
}

.total-pages {
  color: #666;
}

/* Angel Image */
.angel-image-container {
  margin-bottom: 0px;
}

.angel-image {
  width: 200px;
  height: auto;
  object-fit: contain;
}

/* Message Text */
.message-text {
  font-size: 20px;
  font-weight: 500;
  color: #8B8B8B;
  text-align: center;
  margin-bottom: 20px;
  line-height: 1.4;
}

/* Button Container */
.button-container {
  width: 100%;
  display: flex;
  justify-content: center;
}

/* Register Button */
.register-button {
  background-color: #07294E;
  color: white;
  font-size: 16px;
  font-weight: 500;
  padding: 12px 48px;
  border: none;
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.3s ease;
  box-shadow: 0 4px 16px rgba(7, 41, 78, 0.2);
}

.register-button:hover {
  background-color: #0A3B6B;
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(7, 41, 78, 0.3);
}

.register-button:active {
  transform: translateY(0);
  box-shadow: 0 4px 16px rgba(7, 41, 78, 0.2);
}

/* Responsive Design */
@media (max-width: 768px) {
  .main-container {
    padding: 80px 20px 30px 20px;
    min-height: calc(100vh - 80px);
  }
  
  .page-title {
    margin-bottom: 15px;
  }
  
  .page-title h1 {
    font-size: 32px;
  }
  
  .title-underline {
    width: 280px;
  }
  
  .content-section {
    padding: 40px 30px;
    margin: 0 10px;
    height: calc(100vh - 200px);
    max-height: 600px;
    min-height: 450px;
  }
  
  .content-section .children-grid {
    gap: 20px;
  }
  
  .pagination {
    margin-top: 20px;
    gap: 15px;
  }
  
  .pagination-btn {
    width: 35px;
    height: 35px;
  }
  
  .pagination-info {
    font-size: 16px;
  }
  
  .angel-image {
    width: 200px;
  }
  
  .message-text {
    font-size: 22px;
    margin-bottom: 30px;
  }
  
  .register-button {
    font-size: 18px;
    padding: 10px 40px;
  }
}

@media (max-width: 480px) {
  .main-container {
    padding: 70px 15px 25px 15px;
    min-height: calc(100vh - 70px);
  }
  
  .page-title {
    margin-bottom: 10px;
  }
  
  .page-title h1 {
    font-size: 26px;
  }
  
  .title-underline {
    width: 220px;
  }
  
  .content-section {
    padding: 30px 20px;
    margin: 0 5px;
    height: calc(100vh - 160px);
    max-height: 550px;
    min-height: 400px;
  }
  
  .content-section .children-grid {
    gap: 20px;
  }
  
  .pagination {
    margin-top: 15px;
    gap: 10px;
    flex-direction: column;
  }
  
  .pagination-btn {
    width: 30px;
    height: 30px;
  }
  
  .pagination-info {
    font-size: 14px;
    order: -1;
  }
  
  .angel-image {
    width: 140px;
  }
  
  .message-text {
    font-size: 18px;
    margin-bottom: 25px;
  }
  
  .register-button {
    font-size: 16px;
    padding: 8px 32px;
  }
}

/* Custom Date Input Styles */
.custom-date-input {
  position: relative;
  display: flex;
  align-items: center;
  width: 100%;
  cursor: pointer;
}

.date-display-input {
  width: 100%;
  padding: 10px 50px 10px 12px !important;
  border: 2px solid #E5E5E5 !important;
  border-radius: 8px !important;
  font-size: 13.5px !important;
  font-family: 'Pretendard', -apple-system, BlinkMacSystemFont, sans-serif !important;
  height: 40px !important;
  box-sizing: border-box !important;
  cursor: pointer !important;
  background-color: white !important;
  text-overflow: ellipsis !important;
  white-space: nowrap !important;
  overflow: hidden !important;
  line-height: 1.2 !important;
}

.date-display-input:focus {
  outline: none !important;
  border-color: #07294E !important;
}

.calendar-icon {
  position: absolute;
  right: 18px;
  top: 50%;
  transform: translateY(-50%);
  pointer-events: none;
  color: #666;
  flex-shrink: 0;
  width: 18px;
  height: 18px;
}

/* Calendar Modal Styles */
.calendar-overlay {
  position: fixed;
  top: 0;
  left: 0;
  width: 100vw;
  height: 100vh;
  background-color: rgba(0, 0, 0, 0.5);
  display: flex;
  justify-content: center;
  align-items: center;
  z-index: 9999;
  backdrop-filter: blur(4px);
}

.calendar-modal-container {
  background: #FFFFFF;
  border-radius: 20px;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.3);
  width: 380px;
  max-width: 90vw;
  max-height: 90vh;
  overflow: hidden;
  font-family: 'Pretendard', -apple-system, BlinkMacSystemFont, sans-serif;
}

/* Calendar Header */
.calendar-header {
  background: #FEECE9;
  padding: 20px;
  border-bottom: 1px solid #E5E5E5;
}

.year-navigation {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 15px;
}

.month-navigation {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.nav-btn {
  background: none;
  border: none;
  cursor: pointer;
  padding: 8px;
  border-radius: 50%;
  transition: all 0.3s ease;
  color: #07294E;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 36px;
}

.nav-btn:hover {
  background-color: rgba(7, 41, 78, 0.1);
  transform: scale(1.1);
}

.year-display {
  font-size: 18px;
  font-weight: 700;
  color: #07294E;
}

.month-display {
  font-size: 16px;
  font-weight: 600;
  color: #07294E;
}

/* Calendar Body */
.calendar-body {
  padding: 20px;
}

.weekday-header {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  gap: 2px;
  margin-bottom: 10px;
}

.weekday-cell {
  text-align: center;
  padding: 8px 4px;
  font-size: 14px;
  font-weight: 600;
  color: #666;
}

.weekday-cell.sunday {
  color: #E74C3C;
}

.weekday-cell.saturday {
  color: #07294E;
}

.calendar-grid {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  gap: 2px;
}

.date-cell {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  border-radius: 50%;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.3s ease;
  margin: 0 auto;
}

.date-cell.other-month {
  color: #ccc;
  cursor: default;
}

.date-cell.other-month:hover {
  background-color: transparent;
  transform: none;
}

.date-cell.current-month {
  color: #333;
}

.date-cell.current-month:hover {
  background-color: rgba(7, 41, 78, 0.1);
  transform: scale(1.1);
}

.date-cell.today {
  background-color: #FFE8E1;
  color: #07294E;
  font-weight: 600;
}

.date-cell.today:hover {
  background-color: rgba(7, 41, 78, 0.2);
}

.date-cell.selected {
  background-color: #07294E;
  color: white;
  font-weight: 700;
  box-shadow: 0 4px 12px rgba(7, 41, 78, 0.3);
}

.date-cell.selected:hover {
  background-color: #0a3558;
  transform: scale(1.05);
}

.date-cell.disabled {
  color: #ccc;
  cursor: not-allowed;
  opacity: 0.4;
  background-color: #f9f9f9;
}

.date-cell.disabled:hover {
  background-color: #f9f9f9;
  transform: none;
  opacity: 0.4;
}

.today-indicator {
  position: absolute;
  bottom: 4px;
  left: 50%;
  transform: translateX(-50%);
  width: 4px;
  height: 4px;
  background-color: #07294E;
  border-radius: 50%;
}

/* Calendar Footer */
.calendar-footer {
  background: #F8F9FA;
  padding: 16px 20px;
  border-top: 1px solid #E5E5E5;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.footer-actions {
  display: flex;
  gap: 12px;
}

.footer-btn {
  padding: 8px 16px;
  border: none;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.3s ease;
  font-family: 'Pretendard', -apple-system, BlinkMacSystemFont, sans-serif;
}

.clear-btn {
  background: none;
  color: #666;
}

.clear-btn:hover {
  color: #333;
  background-color: rgba(0, 0, 0, 0.05);
}

.cancel-btn {
  background: #E5E5E5;
  color: #666;
}

.cancel-btn:hover {
  background: #D0D0D0;
  color: #333;
}

.confirm-btn {
  background: #07294E;
  color: white;
  box-shadow: 0 2px 8px rgba(7, 41, 78, 0.2);
}

.confirm-btn:hover {
  background: #0a3558;
  transform: translateY(-1px);
  box-shadow: 0 4px 12px rgba(7, 41, 78, 0.3);
}

/* Calendar Responsive */
@media (max-width: 768px) {
  .calendar-modal-container {
    width: 350px;
  }
  
  .calendar-header {
    padding: 16px;
  }
  
  .calendar-body {
    padding: 16px;
  }
  
  .date-cell {
    width: 36px;
    height: 36px;
    font-size: 13px;
  }
  
  .year-display {
    font-size: 16px;
  }
  
  .month-display {
    font-size: 15px;
  }
  
  .nav-btn {
    width: 32px;
    height: 32px;
  }
  
  .date-display-input {
    font-size: 12.5px !important;
    padding: 9px 45px 9px 10px !important;
  }
  
  .calendar-icon {
    right: 16px;
    width: 17px;
    height: 17px;
  }
}

@media (max-width: 480px) {
  .calendar-modal-container {
    width: 320px;
  }
  
  .calendar-header {
    padding: 14px;
  }
  
  .calendar-body {
    padding: 14px;
  }
  
  .date-cell {
    width: 32px;
    height: 32px;
    font-size: 12px;
  }
  
  .weekday-cell {
    font-size: 12px;
    padding: 6px 2px;
  }
  
  .year-display {
    font-size: 15px;
  }
  
  .month-display {
    font-size: 14px;
  }
  
  .nav-btn {
    width: 28px;
    height: 28px;
  }
  
  .calendar-footer {
    padding: 12px 16px;
  }
  
  .footer-btn {
    font-size: 13px;
    padding: 6px 12px;
  }
  
  .date-display-input {
    font-size: 12px !important;
    padding: 8px 42px 8px 9px !important;
  }
  
  .calendar-icon {
    right: 14px;
    width: 16px;
    height: 16px;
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

/* Serial Verification Modal Styles */
.serial-overlay {
  position: fixed;
  top: 0;
  left: 0;
  width: 100vw;
  height: 100vh;
  background-color: rgba(0, 0, 0, 0.5);
  display: flex;
  justify-content: center;
  align-items: center;
  z-index: 10001;
  backdrop-filter: blur(4px);
}

.serial-modal-container {
  background: #FFFFFF;
  border-radius: 16px;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.3);
  width: 380px;
  max-width: 90vw;
  overflow: hidden;
  font-family: 'Pretendard', -apple-system, BlinkMacSystemFont, sans-serif;
  animation: serialModalSlide 0.3s ease-out;
}

@keyframes serialModalSlide {
  from {
    opacity: 0;
    transform: scale(0.9) translateY(-20px);
  }
  to {
    opacity: 1;
    transform: scale(1) translateY(0);
  }
}

.serial-header {
  padding: 20px 20px 0px 20px;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.serial-title {
  font-size: 18px;
  font-weight: 700;
  color: #07294E;
  margin: 0;
}

.serial-close-btn {
  background: none;
  border: none;
  cursor: pointer;
  padding: 8px;
  border-radius: 50%;
  color: #666;
  transition: all 0.3s ease;
  display: flex;
  align-items: center;
  justify-content: center;
}

.serial-close-btn:hover {
  background-color: #f5f5f5;
  color: #333;
}

.serial-body {
  padding: 20px;
  text-align: center;
}

.serial-icon {
  margin-bottom: 16px;
  display: flex;
  justify-content: center;
}

.serial-result-title {
  font-size: 16px;
  font-weight: 700;
  margin: 0 0 12px 0;
}

.serial-result-title.success {
  color: #22C55E;
}

.serial-result-title.error {
  color: #EF4444;
}

.serial-message {
  font-size: 14px;
  color: #666;
  line-height: 1.5;
  margin: 0 0 16px 0;
  word-break: keep-all;
}

.serial-info {
  background: #F8F9FA;
  border-radius: 8px;
  padding: 12px 16px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.serial-label {
  font-size: 13px;
  font-weight: 500;
  color: #666;
}

.serial-value {
  font-size: 14px;
  font-weight: 600;
  font-family: 'Pretendard', -apple-system, BlinkMacSystemFont, sans-serif;
  padding: 4px 8px;
  border-radius: 4px;
}

.serial-value.success {
  color: #22C55E;
  background: #F0FDF4;
}

.serial-value.error {
  color: #EF4444;
  background: #FEF2F2;
}

.serial-footer {
  background: #F8F9FA;
  padding: 14px 20px;
  display: flex;
  justify-content: center;
  border-top: 1px solid #E5E5E5;
}

.serial-btn {
  padding: 10px 28px;
  border: none;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s ease;
  font-family: 'Pretendard', -apple-system, BlinkMacSystemFont, sans-serif;
}

.serial-btn.confirm {
  background: #07294E;
  color: white;
  box-shadow: 0 2px 8px rgba(7, 41, 78, 0.2);
}

.serial-btn.confirm:hover {
  background: #0a3558;
  transform: translateY(-1px);
  box-shadow: 0 4px 12px rgba(7, 41, 78, 0.3);
}

/* Serial Modal Responsive */
@media (max-width: 768px) {
  .serial-modal-container {
    width: 340px;
  }
  
  .serial-header {
    padding: 18px 18px 0px 18px;
  }
  
  .serial-title {
    font-size: 16px;
  }
  
  .serial-body {
    padding: 18px;
  }
  
  .serial-result-title {
    font-size: 15px;
  }
  
  .serial-message {
    font-size: 13px;
  }
  
  .serial-footer {
    padding: 12px 18px;
  }
  
  .serial-btn {
    font-size: 13px;
    padding: 9px 24px;
  }
}

@media (max-width: 480px) {
  .serial-modal-container {
    width: 300px;
  }
  
  .serial-header {
    padding: 16px 16px 0px 16px;
  }
  
  .serial-title {
    font-size: 15px;
  }
  
  .serial-body {
    padding: 16px;
  }
  
  .serial-result-title {
    font-size: 14px;
  }
  
  .serial-message {
    font-size: 12px;
  }
  
  .serial-info {
    flex-direction: column;
    gap: 6px;
    align-items: flex-start;
    padding: 10px 12px;
  }
  
  .serial-footer {
    padding: 10px 16px;
  }
  
  .serial-btn {
    font-size: 12px;
    padding: 8px 20px;
  }
}

/* Children Grid Styles */
.children-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, 280px);
  gap: 80px;
  width: 100%;
  max-width: 900px;
  margin: 0 auto;
  justify-content: center;
}

.gate-overlay {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px 0 16px 0;
  z-index: 5;
}

.child-card {
  background: #07294E;
  border-radius: 20px;
  padding: 0;
  overflow: hidden;
  box-shadow: 0 8px 24px rgba(7, 41, 78, 0.15);
  transition: transform 0.3s ease, box-shadow 0.3s ease;
  cursor: pointer;
  min-height: 360px;
  width: 280px;
  max-width: 280px;
}

.child-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 12px 32px rgba(7, 41, 78, 0.25);
}

.card-header {
  padding: 20px 20px 0;
  display: flex;
  justify-content: flex-end;
  position: relative;
}

.card-menu {
  display: flex;
  flex-direction: column;
  gap: 4px;
  cursor: pointer;
  padding: 5px;
  transition: all 0.3s ease;
  position: relative;
}

.card-menu:hover {
  background-color: rgba(255, 255, 255, 0.1);
  border-radius: 4px;
}

.card-menu span {
  width: 4px;
  height: 4px;
  background-color: rgba(255, 255, 255, 0.7);
  border-radius: 50%;
  transition: background-color 0.3s ease;
}

.card-menu.active span {
  background-color: white;
}

/* Card Actions Menu */
.card-actions {
  position: absolute;
  top: 45px;
  right: 10px;
  background: rgba(255, 255, 255, 0.95);
  border-radius: 8px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
  padding: 8px;
  display: flex;
  flex-direction: column;
  gap: 4px;
  z-index: 10;
  backdrop-filter: blur(10px);
}

.action-btn {
  padding: 8px 16px;
  border: none;
  border-radius: 4px;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.3s ease;
  white-space: nowrap;
  font-family: 'Pretendard';
}

.edit-btn {
  background-color: #07294E;
  color: white;
}

.edit-btn:hover {
  background-color: #0a3558;
  transform: translateY(-1px);
}

.delete-btn {
  background-color: #dc3545;
  color: white;
}

.delete-btn:hover {
  background-color: #c82333;
  transform: translateY(-1px);
}

.card-content {
  padding: 0 30px 30px;
  text-align: center;
  color: white;
  cursor: pointer;
  transition: background-color 0.3s ease;
}



.child-image-container {
  margin: 15px 0 20px;
  display: flex;
  justify-content: center;
  position: relative;
}

.image-skeleton {
  position: absolute;
  width: 120px;
  height: 120px;
  border-radius: 50%;
  background: linear-gradient(90deg, rgba(255,255,255,0.15) 25%, rgba(255,255,255,0.3) 37%, rgba(255,255,255,0.15) 63%);
  background-size: 400% 100%;
  animation: skeleton-shimmer 1.2s ease-in-out infinite;
}

@keyframes skeleton-shimmer {
  0% { background-position: 100% 0; }
  100% { background-position: -100% 0; }
}

.child-image {
  width: 120px;
  height: 120px;
  border-radius: 50%;
  object-fit: cover;
  border: 3px solid rgba(255, 255, 255, 0.2);
  position: relative;
}

.child-name {
  font-size: 20px;
  font-weight: 700;
  margin: 0 0 15px 0;
  color: white;
}

.child-info {
  text-align: center;
}

.child-info p {
  margin: 8px 0;
  font-size: 16px;
  color: rgba(255, 255, 255, 0.9);
  line-height: 1.4;
}

.wake-word, .detection-keywords {
  font-weight: 400;
}

/* Add Card Styles */
.add-card {
  background: #F5F5F5;
  border: 2px dashed #ddd;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.3s ease;
}

.add-card:hover {
  border-color: #07294E;
  background: #f8f9fa;
}

.add-card:hover .add-icon svg {
  stroke: #07294E;
}

.add-card-content {
  text-align: center;
  color: #999;
}

.add-icon {
  margin-bottom: 15px;
}

.add-text {
  font-size: 16px;
  font-weight: 500;
  margin: 0;
  color: #999;
}

.add-card:hover .add-text {
  color: #07294E;
}

/* Responsive for Children Grid */
@media (max-width: 768px) {
  .children-grid {
    grid-template-columns: 1fr;
    gap: 15px;
    margin: 0 10px;
  }
  
  .child-card {
    min-height: 280px;
    width: 100%;
    max-width: 350px;
    margin: 0 auto;
  }
  
  .card-content {
    padding: 0 25px 25px;
  }
  
  .child-image {
    width: 80px;
    height: 80px;
  }
  
  .child-name {
    font-size: 18px;
    margin: 0 0 12px 0;
  }
  
  .child-info p {
    font-size: 13px;
  }
  
  .main-container {
    padding: 80px 15px 30px 15px;
  }
  
  .page-title {
    margin-bottom: 30px;
  }
}

/* Modal Styles */
.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  width: 100vw;
  height: 100vh;
  background-color: rgba(0, 0, 0, 0.5);
  display: flex;
  justify-content: center;
  align-items: center;
  z-index: 2000;
  backdrop-filter: blur(4px);
}

.modal-container {
  background: #FFFFFF;
  border-radius: 20px;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.3);
  display: flex;
  max-width: 1000px;
  width: 90%;
  max-height: 90vh;
  overflow: hidden;
  position: relative;
}

.modal-close-btn {
  position: absolute;
  top: 10px;
  right: 10px;
  background: none;
  border: none;
  width: 80px;
  height: 80px;
  padding: 0px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  color: #07294E;
  transition: all 0.3s ease;
  z-index: 10;
}

.modal-close-btn:hover {
  background-color: #f5f5f5;
  color: #333;
}

.modal-close-btn:active {
  transform: scale(0.95);
}

/* Left Section - Profile */
.modal-left {
  background: #FEECE9;
  padding: 40px;
  width: 350px;
  display: flex;
  flex-direction: column;
}

.profile-title {
  font-size: 24px;
  font-weight: 700;
  color: #07294E;
  margin-bottom: 20px;
  text-align: center;
}

.profile-image-container {
  display: flex;
  justify-content: center;
  margin-bottom: 20px;
}

.profile-image {
  width: 120px;
  height: 120px;
  border-radius: 50%;
  overflow: hidden;
  cursor: pointer;
  border: 4px solid #FFFFFF;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.1);
  transition: transform 0.3s ease;
}

.profile-image:hover {
  transform: scale(1.05);
}

.profile-image.disabled {
  cursor: not-allowed;
  opacity: 0.7;
}

.profile-image.disabled:hover {
  transform: none;
}

.profile-image.disabled {
  cursor: not-allowed;
  opacity: 0.7;
}

.profile-image.disabled:hover {
  transform: none;
}

.profile-image img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.profile-placeholder {
  width: 100%;
  height: 100%;
  background: #F5F5F5;
  display: flex;
  align-items: center;
  justify-content: center;
}

.input-group {
  margin-bottom: 16px;
}

.input-group .description {
  font-size: 11px;
  color: #666;
  line-height: 1.6;
  margin-left: 6px;
  margin-bottom: 12px;
  text-align: left;
}

.input-group.half {
  flex: 1;
}

.input-group.horizontal {
  display: flex;
  align-items: center;
  gap: 8px;
}

.input-group.horizontal label {
  flex-shrink: 0;
  min-width: 100px;
  margin-bottom: 0;
  text-align: left;
}

.horizontal-input {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 10px;
}

.horizontal-input label {
  flex-shrink: 0;
  min-width: 100px;
  margin-bottom: 0;
  text-align: left;
}

.horizontal-input input {
  flex: 1;
}

.input-description {
  margin-left: 100px;
  margin-top: 8px;
}

.input-description .description {
  margin-bottom: 0;
}

.input-group label {
  display: block;
  font-size: 16px;
  font-weight: 600;
  color: #333;
  margin-bottom: 6px;
  text-align: left;
}

.input-group input,
.input-group textarea {
  width: 100%;
  padding: 10px 12px;
  border: 2px solid #E5E5E5;
  border-radius: 8px;
  font-size: 14px;
  font-family: 'Pretendard', -apple-system, BlinkMacSystemFont, sans-serif;
  transition: border-color 0.3s ease;
  box-sizing: border-box;
  height: 40px;
}

.input-group input:focus,
.input-group textarea:focus {
  outline: none;
  border-color: #07294E;
}

.input-group input::placeholder,
.input-group textarea::placeholder {
  font-family: 'Pretendard', -apple-system, BlinkMacSystemFont, sans-serif;
  color: #999;
}

.input-group textarea {
  height: 80px;
  resize: vertical;
}

/* (reverted) 제거된 personality-hint 스타일 */

.age-gender-container {
  display: flex;
  gap: 15px;
}

.gender-buttons {
  display: flex;
  gap: 8px;
}

.gender-btn {
  flex: 1;
  padding: 10px;
  border: 2px solid #E5E5E5;
  border-radius: 8px;
  background: white;
  color: #666;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.3s ease;
}

.gender-btn.active {
  border-color: #07294E;
  background: #07294E;
  color: white;
}

/* Right Section - Additional Info */
.modal-right {
  padding: 40px 0px 20px 0px;
  flex: 1;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.info-section {
  width: 100%;
  max-width: 500px;
  display: flex;
  flex-direction: column;
}

.section-title {
  font-size: 20px;
  font-weight: 700;
  color: #07294E;
  margin-bottom: 25px;
  text-align: left;
}

.description {
  font-size: 12px;
  color: #666;
  line-height: 1.4;
  margin-bottom: 12px;
  text-align: left;
}

.description.inline {
  text-align: left;
  margin-bottom: 0;
  flex: 1;
}

.description.aligned {
  margin-left: 115px;
  text-align: left;
  margin-bottom: 12px;
}

.title-input-row {
  display: flex;
  align-items: center;
  gap: 15px;
  margin-bottom: 8px;
}

.field-title {
  font-size: 16px;
  font-weight: 600;
  color: #333;
  min-width: 100px;
  flex-shrink: 0;
  text-align: left;
  margin: 0;
}

.title-input-row input {
  flex: 1;
}

.title-input-row .description {
  flex: 1;
  margin: 0;
}

.serial-input-container {
  display: flex;
  gap: 8px;
  align-items: center;
  flex: 1;
}

.serial-input-container input {
  flex: 1;
  padding: 10px 12px;
  border: 2px solid #E5E5E5;
  border-radius: 8px;
  font-size: 14px;
  font-family: 'Pretendard', -apple-system, BlinkMacSystemFont, sans-serif;
  height: 40px;
  box-sizing: border-box;
}

.serial-input-container input::placeholder {
  font-family: 'Pretendard', -apple-system, BlinkMacSystemFont, sans-serif;
  color: #999;
}

.lookup-btn {
  background: #E8F4FF;
  color: #07294E;
  border: 1px solid #E5E5E5;
  padding: 0 16px;
  border-radius: 8px;
  font-size: 12px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.3s ease;
  white-space: nowrap;
  height: 40px;
  box-sizing: border-box;
}

.lookup-btn:hover:not(:disabled) {
  background: #D4EDFF;
  border-color: #07294E;
}

.lookup-btn:disabled {
  background: #f5f5f5;
  color: #999;
  cursor: not-allowed;
  border-color: #ddd;
}

.keywords-section {
  margin: 15px 0;
}

.keywords-section.aligned {
  margin-left: 115px;
}

.sub-label {
  font-size: 14px;
  font-weight: 600;
  color: #333;
  margin-bottom: 8px;
  display: block;
  text-align: left;
}

.sub-label.aligned {
  margin-left: 0;
}

.keyword-input-container {
  display: flex;
  gap: 8px;
  margin-bottom: 15px;
}

.keyword-input-container input {
  flex: 1;
  padding: 10px 12px;
  border: 2px solid #E5E5E5;
  border-radius: 8px;
  font-size: 14px;
  font-family: 'Pretendard', -apple-system, BlinkMacSystemFont, sans-serif;
  height: 40px;
  box-sizing: border-box;
}

.keyword-input-container input::placeholder {
  font-family: 'Pretendard', -apple-system, BlinkMacSystemFont, sans-serif;
  color: #999;
}

.add-keyword-btn {
  background: #07294E;
  color: white;
  padding: 0 20px;
  border: none;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: background-color 0.3s ease;
  height: 40px;
  box-sizing: border-box;
}

.add-keyword-btn:hover {
  background: #0A3B6B;
}

.selected-keywords {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 15px;
  justify-content: flex-start;
}

.keyword-tag {
  background: #FFE8E1;
  color: #07294E;
  padding: 6px 12px;
  border-radius: 20px;
  font-size: 12px;
  font-weight: 500;
  display: flex;
  align-items: center;
  gap: 6px;
}

.remove-btn {
  background: none;
  border: none;
  color: #999;
  cursor: pointer;
  font-size: 16px;
  padding: 0;
  width: 16px;
  height: 16px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
}

.remove-btn:hover {
  background: #ddd;
  color: #666;
}

.keyword-description {
  font-size: 11px;
  color: #999;
  line-height: 1.4;
  margin-top: 8px;
  text-align: left;
}

.keyword-description.aligned {
  margin-left: 115px;
  margin-top: 12px;
}

.modal-actions {
  margin-top: 30px;
  display: flex;
  justify-content: center;
}

.save-button {
  background: #07294E;
  color: white;
  padding: 14px 40px;
  border: none;
  border-radius: 10px;
  font-size: 16px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s ease;
  box-shadow: 0 4px 16px rgba(7, 41, 78, 0.2);
}

.save-button:hover {
  background: #0A3B6B;
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(7, 41, 78, 0.3);
}

.save-button:disabled {
  background: #cccccc;
  cursor: not-allowed;
  transform: none;
  box-shadow: none;
}

/* Loading Spinner */
.loading-container {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 100px 20px;
  text-align: center;
}

.loading-spinner {
  width: 50px;
  height: 50px;
  border: 4px solid #f3f3f3;
  border-top: 4px solid #07294E;
  border-radius: 50%;
  animation: spin 1s linear infinite;
  margin-bottom: 20px;
}

@keyframes spin {
  0% { transform: rotate(0deg); }
  100% { transform: rotate(360deg); }
}

/* Responsive Modal */
@media (max-width: 768px) {
  .modal-container {
    flex-direction: column;
    width: 95%;
    max-height: 95vh;
  }
  
  .modal-left {
    width: 100%;
    padding: 30px 20px;
  }
  
  .modal-right {
    padding: 30px 20px;
  }
  
  .age-gender-container {
    flex-direction: column;
    gap: 10px;
  }
}
</style>