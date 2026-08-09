package com.cineon.review.like;

public record ReviewLikeResponse(
        boolean liked,
        long likeCount
){}
